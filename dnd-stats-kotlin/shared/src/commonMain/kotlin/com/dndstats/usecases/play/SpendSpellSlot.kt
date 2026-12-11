package com.dndstats.usecases.play

import com.dndstats.domain.PlayEvent
import com.dndstats.domain.maxSlots
import com.dndstats.domain.spendSlot
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.Clock
import com.dndstats.usecases.Played
import com.dndstats.usecases.recordPlay
import com.dndstats.usecases.systemClock
import kotlin.uuid.Uuid

class SpendSpellSlot(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val id: Uuid, val level: Int)

    sealed interface Output {
        data object Spent : Output

        data object NoSlotsLeft : Output

        data object NoSuchSlotLevel : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        if (input.level !in character.maxSlots()) return Output.NoSuchSlotLevel
        val spent = character.spendSlot(input.level) ?: return Output.NoSlotsLeft
        val played = Played(spent, PlayEvent.SlotSpent(input.level))
        return if (store.recordPlay(input.id, character, played, clock)) Output.Spent else Output.NotFound
    }
}
