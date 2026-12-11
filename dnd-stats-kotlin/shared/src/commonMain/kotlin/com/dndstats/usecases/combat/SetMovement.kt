package com.dndstats.usecases.combat

import com.dndstats.domain.Character
import com.dndstats.domain.MovementError
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Validated
import com.dndstats.domain.withMovement
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.Clock
import com.dndstats.usecases.Played
import com.dndstats.usecases.recordPlay
import com.dndstats.usecases.systemClock
import kotlin.uuid.Uuid

class SetMovement(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val id: Uuid, val feet: Int)

    sealed interface Output {
        data object Applied : Output

        data class Invalid(val errors: List<MovementInputError>) : Output

        data object NotInCombat : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        val moved = character.withMovement(input.feet) ?: return Output.NotInCombat
        return save(input.id, character, moved)
    }

    private fun save(id: Uuid, before: Character, moved: Validated<Character, MovementError>): Output = when (moved) {
        is Validated.Invalid -> Output.Invalid(moved.errors.map { it.toInputError() })
        is Validated.Valid -> {
            val event = PlayEvent.Moved(before.feetMoved(), moved.value.feetMoved())
            if (store.recordPlay(id, before, Played(moved.value, event), clock)) Output.Applied else Output.NotFound
        }
    }

    private fun Character.feetMoved(): Int = playState.combat?.feetMoved ?: 0

    private fun MovementError.toInputError(): MovementInputError = when (this) {
        is MovementError.Invalid -> MovementInputError.Invalid(max, step)
    }
}
