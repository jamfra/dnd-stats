package com.dndstats.usecases.play

import com.dndstats.domain.Character
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.SlotSpend
import com.dndstats.domain.SpellLevel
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
        val level = SpellLevel.parse(input.level) ?: return Output.NoSuchSlotLevel
        return when (val spend = character.spendSlot(level)) {
            SlotSpend.NoSuchLevel -> Output.NoSuchSlotLevel
            SlotSpend.NoneLeft -> Output.NoSlotsLeft
            is SlotSpend.Spent -> record(input.id, level, character, spend.character)
        }
    }

    private fun record(id: Uuid, level: SpellLevel, before: Character, spent: Character): Output {
        val played = Played(spent, PlayEvent.SlotSpent(level))
        return if (store.recordPlay(id, before, played, clock)) Output.Spent else Output.NotFound
    }
}
