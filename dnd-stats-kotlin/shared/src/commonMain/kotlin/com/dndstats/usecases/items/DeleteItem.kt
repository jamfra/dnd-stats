package com.dndstats.usecases.items

import com.dndstats.domain.item
import com.dndstats.domain.removeItem
import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class DeleteItem(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val itemId: Uuid)

    sealed interface Output {
        data object Deleted : Output

        data object CharacterNotFound : Output

        data object ItemNotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.characterId) ?: return Output.CharacterNotFound
        if (character.item(input.itemId) == null) return Output.ItemNotFound
        val updated = store.update(input.characterId, character.removeItem(input.itemId))
        return if (updated) Output.Deleted else Output.CharacterNotFound
    }
}
