package com.dndstats.usecases.character

import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Validated
import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class EditCharacter(private val store: CharacterStore) {
    data class Input(val id: Uuid, val character: CharacterInput)

    sealed interface Output {
        data object Edited : Output

        data class Invalid(val errors: List<CharacterInputError>) : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output = when (val details = input.character.toDetails()) {
        is Validated.Invalid -> Output.Invalid(details.errors)
        is Validated.Valid -> update(input.id, details.value)
    }

    private fun update(id: Uuid, details: CharacterDetails): Output {
        val character = store.get(id) ?: return Output.NotFound
        return if (store.update(id, character.withDetails(details))) Output.Edited else Output.NotFound
    }
}
