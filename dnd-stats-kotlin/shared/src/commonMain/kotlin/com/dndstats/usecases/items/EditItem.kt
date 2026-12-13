package com.dndstats.usecases.items

import com.dndstats.domain.Item
import com.dndstats.domain.Validated
import com.dndstats.domain.item
import com.dndstats.domain.replaceItem
import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class EditItem(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val itemId: Uuid, val item: ItemInput)

    sealed interface Output {
        data object Edited : Output

        data class Invalid(val errors: List<ItemInputError>) : Output

        data object CharacterNotFound : Output

        data object ItemNotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output = when (val item = input.item.toItem(input.itemId)) {
        is Validated.Invalid -> Output.Invalid(item.errors)
        is Validated.Valid -> replace(input.characterId, item.value, input.item.count)
    }

    private fun replace(characterId: Uuid, item: Item, count: Int): Output {
        val character = store.get(characterId) ?: return Output.CharacterNotFound
        if (character.item(item.id) == null) return Output.ItemNotFound
        return if (store.update(characterId, character.replaceItem(item, count))) Output.Edited else Output.CharacterNotFound
    }
}
