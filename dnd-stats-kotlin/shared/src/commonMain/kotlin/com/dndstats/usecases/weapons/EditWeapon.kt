package com.dndstats.usecases.weapons

import com.dndstats.domain.Validated
import com.dndstats.domain.Weapon
import com.dndstats.domain.hasWeapon
import com.dndstats.domain.replaceWeapon
import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class EditWeapon(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val weaponId: Uuid, val weapon: WeaponInput)

    sealed interface Output {
        data object Edited : Output

        data class Invalid(val errors: List<WeaponInputError>) : Output

        data object CharacterNotFound : Output

        data object WeaponNotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output = when (val weapon = input.weapon.toWeapon(input.weaponId)) {
        is Validated.Invalid -> Output.Invalid(weapon.errors)
        is Validated.Valid -> replace(input.characterId, weapon.value)
    }

    private fun replace(characterId: Uuid, weapon: Weapon): Output {
        val character = store.get(characterId) ?: return Output.CharacterNotFound
        if (!character.hasWeapon(weapon.id)) return Output.WeaponNotFound
        val updated = store.update(characterId, character.replaceWeapon(weapon))
        return if (updated) Output.Edited else Output.CharacterNotFound
    }
}
