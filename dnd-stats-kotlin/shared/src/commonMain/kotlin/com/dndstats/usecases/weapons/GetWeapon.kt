package com.dndstats.usecases.weapons

import com.dndstats.domain.attackWith
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.sheet.WeaponSummary
import com.dndstats.usecases.sheet.toWeaponSummary
import kotlin.uuid.Uuid

class GetWeapon(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val weaponId: Uuid)

    sealed interface Output {
        data class Found(val weapon: WeaponSummary, val characterName: String) : Output

        data object CharacterNotFound : Output

        data object WeaponNotFound : Output
    }

    fun execute(input: Input): Output {
        val character = store.get(input.characterId) ?: return Output.CharacterNotFound
        val weapon = character.weapons.firstOrNull { it.id == input.weaponId } ?: return Output.WeaponNotFound
        return Output.Found(character.attackWith(weapon).toWeaponSummary(), character.details.name.value)
    }
}
