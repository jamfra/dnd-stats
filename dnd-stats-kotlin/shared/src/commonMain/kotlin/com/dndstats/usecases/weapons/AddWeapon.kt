package com.dndstats.usecases.weapons

import com.dndstats.domain.Validated
import com.dndstats.domain.Weapon
import com.dndstats.domain.addWeapon
import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class AddWeapon(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val weapon: WeaponInput)

    sealed interface Output {
        data class Added(val weaponId: Uuid) : Output

        data class Invalid(val errors: List<WeaponInputError>) : Output

        data object CharacterNotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output = when (val weapon = input.weapon.toWeapon(Uuid.random())) {
        is Validated.Invalid -> Output.Invalid(weapon.errors)
        is Validated.Valid -> add(input.characterId, weapon.value)
    }

    private fun add(characterId: Uuid, weapon: Weapon): Output {
        val character = store.get(characterId) ?: return Output.CharacterNotFound
        val updated = store.update(characterId, character.addWeapon(weapon))
        return if (updated) Output.Added(weapon.id) else Output.CharacterNotFound
    }
}
