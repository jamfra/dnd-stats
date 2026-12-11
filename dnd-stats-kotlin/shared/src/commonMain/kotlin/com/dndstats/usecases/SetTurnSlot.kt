package com.dndstats.usecases

import com.dndstats.domain.PlayEvent
import com.dndstats.domain.withSlot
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
        val changed = character.withSlot(slot, input.used) ?: return Output.NotInCombat
        val played = Played(changed, PlayEvent.TurnSlotChanged(slot, input.used))
        return if (store.recordPlay(input.id, character, played, clock)) Output.Applied else Output.NotFound
    }
}
