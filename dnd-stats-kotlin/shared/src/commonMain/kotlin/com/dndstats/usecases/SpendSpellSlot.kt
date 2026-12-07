package com.dndstats.usecases

import com.dndstats.domain.maxSlots
import com.dndstats.domain.spendSlot
import kotlin.uuid.Uuid

class SpendSpellSlot(private val store: CharacterStore) {
    data class Input(val id: Uuid, val level: Int)

    sealed interface Output {
        data object Spent : Output

        data object NoSlotsLeft : Output

        data object NoSuchSlotLevel : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        if (input.level !in character.maxSlots()) return Output.NoSuchSlotLevel
        val spent = character.spendSlot(input.level) ?: return Output.NoSlotsLeft
        return if (store.update(input.id, spent)) Output.Spent else Output.NotFound
    }
}
