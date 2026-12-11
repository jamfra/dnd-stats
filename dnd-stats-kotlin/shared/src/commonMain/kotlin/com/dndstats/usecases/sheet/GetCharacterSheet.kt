package com.dndstats.usecases.sheet

import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class GetCharacterSheet(private val store: CharacterStore) {
    data class Input(val id: Uuid)

    sealed interface Output {
        data class Found(val sheet: CharacterSheet) : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.get(input.id)?.let { Output.Found(it.toSheet()) } ?: Output.NotFound
}
