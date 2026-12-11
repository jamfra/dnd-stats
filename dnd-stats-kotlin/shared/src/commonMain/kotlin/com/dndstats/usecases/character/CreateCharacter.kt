package com.dndstats.usecases.character

import com.dndstats.domain.Character
import com.dndstats.domain.Validated
import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class CreateCharacter(private val store: CharacterStore) {
    data class Input(val character: CharacterInput)

    sealed interface Output {
        data class Created(val id: Uuid) : Output

        data class Invalid(val errors: List<CharacterInputError>) : Output
    }

    fun execute(input: Input): Output = when (val details = input.character.toDetails()) {
        is Validated.Invalid -> Output.Invalid(details.errors)
        is Validated.Valid -> Output.Created(store.save(Character(details.value)))
    }
}
