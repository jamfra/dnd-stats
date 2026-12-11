package com.dndstats.usecases.character

import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class DeleteCharacter(private val store: CharacterStore) {
    data class Input(val id: Uuid)

    sealed interface Output {
        data object Deleted : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = if (store.delete(input.id)) Output.Deleted else Output.NotFound
}
