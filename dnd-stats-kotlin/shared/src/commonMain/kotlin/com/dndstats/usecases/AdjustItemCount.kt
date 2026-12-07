package com.dndstats.usecases

import com.dndstats.domain.adjustItemCount
import com.dndstats.domain.item
import kotlin.uuid.Uuid

class AdjustItemCount(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val itemId: Uuid, val delta: Int)

    sealed interface Output {
        data object Adjusted : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output {
        val character = store.get(input.characterId)
        val item = character?.item(input.itemId) ?: return Output.NotFound
        val updated = store.update(input.characterId, character.adjustItemCount(item, input.delta))
        return if (updated) Output.Adjusted else Output.NotFound
    }
}
