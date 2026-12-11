package com.dndstats.usecases

import com.dndstats.domain.withSlot
import kotlin.uuid.Uuid

class SetTurnSlot(private val store: CharacterStore) {
    data class Input(val id: Uuid, val slot: Slot, val used: Boolean)

    sealed interface Output {
        data object Applied : Output

        data object NotInCombat : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        val changed = character.withSlot(input.slot.toDomain(), input.used) ?: return Output.NotInCombat
        return if (store.update(input.id, changed)) Output.Applied else Output.NotFound
    }
}
