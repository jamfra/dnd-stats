package com.dndstats.usecases.weapons

import com.dndstats.domain.Validated
import com.dndstats.domain.Weapon
import com.dndstats.domain.attackWith
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.toOption
import kotlin.uuid.Uuid

class PreviewAttack(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val weapon: WeaponInput)

    sealed interface Output {
        data class Preview(
            val attackBonus: Int,
            val damageDice: String,
            val damageBonus: Int,
            val damageType: DamageTypeOption,
        ) : Output

        data class Invalid(val errors: List<WeaponInputError>) : Output

        data object CharacterNotFound : Output
    }

    fun execute(input: Input): Output = when (val weapon = input.weapon.toWeapon(Uuid.random())) {
        is Validated.Invalid -> Output.Invalid(weapon.errors)
        is Validated.Valid -> preview(input.characterId, weapon.value)
    }

    private fun preview(characterId: Uuid, weapon: Weapon): Output {
        val character = store.get(characterId) ?: return Output.CharacterNotFound
        val attack = character.attackWith(weapon)
        return Output.Preview(
            attackBonus = attack.attackBonus,
            damageDice = weapon.damageDice.toString(),
            damageBonus = attack.damageBonus,
            damageType = weapon.damageType.toOption(),
        )
    }
}
