package com.dndstats.usecases.items

import com.dndstats.domain.item
import com.dndstats.domain.itemCount
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.sheet.ItemSummary
import com.dndstats.usecases.sheet.toSummary
import kotlin.uuid.Uuid

class GetItem(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val itemId: Uuid)

    sealed interface Output {
        data class Found(val item: ItemSummary, val characterName: String) : Output

        data object CharacterNotFound : Output

        data object ItemNotFound : Output
    }

    fun execute(input: Input): Output {
        val character = store.get(input.characterId) ?: return Output.CharacterNotFound
        val item = character.item(input.itemId) ?: return Output.ItemNotFound
        return Output.Found(item.toSummary(character.itemCount(item)), character.details.name.value)
    }
}
