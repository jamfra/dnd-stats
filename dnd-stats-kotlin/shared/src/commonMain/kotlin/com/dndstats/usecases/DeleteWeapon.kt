package com.dndstats.usecases

import kotlin.uuid.Uuid

class DeleteWeapon(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val weaponId: Uuid)

    fun execute(input: Input) {
        val character = store.get(input.characterId)
        if (!character.hasWeapon(input.weaponId)) {
            throw WeaponNotFoundException(input.weaponId)
        }
        if (!store.update(input.characterId, character.removeWeapon(input.weaponId))) {
            throw CharacterNotFoundException(input.characterId)
        }
    }
}
