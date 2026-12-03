package com.dndstats.usecases

import kotlin.uuid.Uuid

class EditWeapon(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val weaponId: Uuid, val weapon: WeaponInput)

    fun execute(input: Input) {
        val weapon = input.weapon.toWeapon(input.weaponId)
        val character = store.get(input.characterId)
        if (!character.hasWeapon(input.weaponId)) {
            throw WeaponNotFoundException(input.weaponId)
        }
        if (!store.update(input.characterId, character.replaceWeapon(weapon))) {
            throw CharacterNotFoundException(input.characterId)
        }
    }
}
