package com.dndstats.usecases

import com.dndstats.domain.Character
import com.dndstats.domain.MovementError
import com.dndstats.domain.Validated
import com.dndstats.domain.withMovement
import kotlin.uuid.Uuid

class SetMovement(private val store: CharacterStore) {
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
        return save(input.id, moved)
    }

    private fun save(id: Uuid, moved: Validated<Character, MovementError>): Output = when (moved) {
        is Validated.Invalid -> Output.Invalid(moved.errors.map { it.toInputError() })
        is Validated.Valid -> if (store.update(id, moved.value)) Output.Applied else Output.NotFound
    }

    private fun MovementError.toInputError(): MovementInputError = when (this) {
        is MovementError.Invalid -> MovementInputError.Invalid(max, step)
    }
}
