package com.dndstats.usecases.combat

import com.dndstats.domain.Character
import com.dndstats.domain.Feet
import com.dndstats.domain.Movement
import com.dndstats.domain.MovementError
import com.dndstats.domain.PlayEvent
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
        return when (val movement = character.withMovement(input.feet)) {
            Movement.NotInCombat -> Output.NotInCombat
            is Movement.Invalid -> Output.Invalid(listOf(movement.error.toInputError()))
            is Movement.Moved -> save(input.id, character, movement.character)
        }
    }

    private fun save(id: Uuid, before: Character, moved: Character): Output {
        val event = PlayEvent.Moved(before.feetMoved(), moved.feetMoved())
        return if (store.recordPlay(id, before, Played(moved, event), clock)) Output.Applied else Output.NotFound
    }

    private fun Character.feetMoved(): Feet = playState.combat?.feetMoved ?: Feet.ZERO

    private fun MovementError.toInputError(): MovementInputError = when (this) {
        is MovementError.Invalid -> MovementInputError.Invalid(max.value, Feet.STEP)
    }
}
