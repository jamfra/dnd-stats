package com.dndstats.usecases.items

import com.dndstats.domain.Item
import com.dndstats.domain.Validated
import com.dndstats.domain.addItem
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.change
import kotlin.uuid.Uuid

class AddItem(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val item: ItemInput)

    sealed interface Output {
        data class Added(val itemId: Uuid) : Output

        data class Invalid(val errors: List<ItemInputError>) : Output

        data object CharacterNotFound : Output
    }

    fun execute(input: Input): Output = when (val item = input.item.toItem(Uuid.random())) {
        is Validated.Invalid -> Output.Invalid(item.errors)
        is Validated.Valid -> add(input.characterId, item.value, input.item.count)
    }

    private fun add(characterId: Uuid, item: Item, count: Int): Output =
        if (store.change(characterId) { it.addItem(item, count) }) Output.Added(item.id) else Output.CharacterNotFound
}
