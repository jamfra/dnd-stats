package com.dndstats.usecases.weapons

import com.dndstats.domain.unequip
import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class UnequipWeapon(private val store: CharacterStore) {
    data class Input(val characterId: Uuid)

    sealed interface Output {
        data object Unequipped : Output

        data object CharacterNotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.characterId) ?: return Output.CharacterNotFound
        val updated = store.update(input.characterId, character.unequip())
        return if (updated) Output.Unequipped else Output.CharacterNotFound
    }
}
