package com.dndstats.usecases.play

import com.dndstats.domain.PlayEvent
import com.dndstats.domain.SpellLevel
import com.dndstats.domain.maxSlots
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
        val level = SpellLevel.parse(input.level)?.takeIf { it in character.maxSlots() } ?: return Output.NoSuchSlotLevel
        val played = Played(character.restoreSlot(level), PlayEvent.SlotRestored(level.value))
        return if (store.recordPlay(input.id, character, played, clock)) Output.Restored else Output.NotFound
    }
}
