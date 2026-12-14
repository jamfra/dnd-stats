package com.dndstats.usecases.weapons

import com.dndstats.domain.hasWeapon
import com.dndstats.domain.removeWeapon
import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class DeleteWeapon(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val weaponId: Uuid)

    sealed interface Output {
        data object Deleted : Output

        data object CharacterNotFound : Output

        data object WeaponNotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.characterId) ?: return Output.CharacterNotFound
        if (!character.hasWeapon(input.weaponId)) return Output.WeaponNotFound
        val updated = store.update(input.characterId, character.removeWeapon(input.weaponId))
        return if (updated) Output.Deleted else Output.CharacterNotFound
    }
}
