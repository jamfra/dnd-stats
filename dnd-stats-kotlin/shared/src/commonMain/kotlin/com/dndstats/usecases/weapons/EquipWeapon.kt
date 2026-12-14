package com.dndstats.usecases.weapons

import com.dndstats.domain.Equip
import com.dndstats.domain.equip
import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class EquipWeapon(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val weaponId: Uuid)

    sealed interface Output {
        data object Equipped : Output

        data object CharacterNotFound : Output

        data object WeaponNotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.characterId) ?: return Output.CharacterNotFound
        return when (val equip = character.equip(input.weaponId)) {
            Equip.NotCarried -> Output.WeaponNotFound
            is Equip.Equipped -> if (store.update(input.characterId, equip.character)) Output.Equipped else Output.CharacterNotFound
        }
    }
}
