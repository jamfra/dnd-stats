package com.dndstats.usecases

import kotlin.uuid.Uuid

class AddWeapon(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val weapon: WeaponInput)

    data class Output(val weaponId: Uuid)

    fun execute(input: Input): Output {
        val weapon = input.weapon.toWeapon(Uuid.random())
        val character = store.get(input.characterId)
        if (!store.update(input.characterId, character.addWeapon(weapon))) {
            throw CharacterNotFoundException(input.characterId)
        }
        return Output(weaponId = weapon.id)
    }
}
