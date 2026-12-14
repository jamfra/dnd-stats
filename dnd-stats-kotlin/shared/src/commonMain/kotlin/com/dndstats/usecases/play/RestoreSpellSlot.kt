package com.dndstats.usecases.play

import com.dndstats.domain.Character
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.SlotRestore
import com.dndstats.domain.SpellLevel
import com.dndstats.domain.restoreSlot
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.Clock
import com.dndstats.usecases.Played
import com.dndstats.usecases.recordPlay
import com.dndstats.usecases.systemClock
import kotlin.uuid.Uuid

class RestoreSpellSlot(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val id: Uuid, val level: Int)

    sealed interface Output {
        data object Restored : Output

        data object NoSuchSlotLevel : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        val level = SpellLevel.parse(input.level) ?: return Output.NoSuchSlotLevel
        return when (val restore = character.restoreSlot(level)) {
            SlotRestore.NoSuchLevel -> Output.NoSuchSlotLevel
            is SlotRestore.Restored -> record(input.id, level, character, restore.character)
        }
    }

    private fun record(id: Uuid, level: SpellLevel, before: Character, restored: Character): Output {
        val played = Played(restored, PlayEvent.SlotRestored(level))
        return if (store.recordPlay(id, before, played, clock)) Output.Restored else Output.NotFound
    }
}
