package com.dndstats.usecases.combat

import com.dndstats.domain.CombatChange
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.withSlot
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.Clock
import com.dndstats.usecases.Played
import com.dndstats.usecases.recordPlay
import com.dndstats.usecases.systemClock
import kotlin.uuid.Uuid

class SetTurnSlot(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val id: Uuid, val slot: Slot, val used: Boolean)

    sealed interface Output {
        data object Applied : Output

        data object NotInCombat : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        val slot = input.slot.toDomain()
        val changed = when (val change = character.withSlot(slot, input.used)) {
            CombatChange.NotInCombat -> return Output.NotInCombat
            is CombatChange.Changed -> change.character
        }
        val played = Played(changed, PlayEvent.TurnSlotChanged(slot, input.used))
        return if (store.recordPlay(input.id, character, played, clock)) Output.Applied else Output.NotFound
    }
}
