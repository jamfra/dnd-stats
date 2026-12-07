package com.dndstats.usecases

import com.dndstats.domain.maxSlots
import com.dndstats.domain.restoreSlot
import kotlin.uuid.Uuid

class RestoreSpellSlot(private val store: CharacterStore) {
    data class Input(val id: Uuid, val level: Int)

    sealed interface Output {
        data object Restored : Output

        data object NoSuchSlotLevel : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        if (input.level !in character.maxSlots()) return Output.NoSuchSlotLevel
        return if (store.update(input.id, character.restoreSlot(input.level))) Output.Restored else Output.NotFound
    }
}
