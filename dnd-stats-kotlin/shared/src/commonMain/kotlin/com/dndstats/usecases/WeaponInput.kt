package com.dndstats.usecases

import com.dndstats.domain.DamageDice
import com.dndstats.domain.DamageType
import com.dndstats.domain.Weapon
import com.dndstats.domain.WeaponAbility
import kotlin.uuid.Uuid

data class WeaponInput(
    val name: String,
    val diceCount: Int,
    val dieSize: Int,
    val damageType: String,
    val ability: String,
    val magicBonus: Int,
    val proficient: Boolean,
) {
    companion object {
        val AVAILABLE_DIE_SIZES: List<Int> = DamageDice.DIE_SIZES
        val AVAILABLE_DAMAGE_TYPES: List<String> = DamageType.entries.map { it.displayName }
        val AVAILABLE_ABILITIES: List<String> = WeaponAbility.entries.map { it.displayName }
    }

    internal fun toWeapon(id: Uuid): Weapon {
        val errors = mutableListOf<String>()

        if (name.isBlank()) {
            errors.add("Weapon name is required")
        } else if (name.trim().length > 50) {
            errors.add("Weapon name must be 50 characters or fewer")
        }

        if (diceCount !in 1..10) {
            errors.add("Number of damage dice must be between 1 and 10")
        }

        if (dieSize !in DamageDice.DIE_SIZES) {
            errors.add("Die size must be one of ${DamageDice.DIE_SIZES.joinToString(", ")}")
        }

        val type = DamageType.from(damageType)
        if (type == null) {
            errors.add("Damage type must be one of the 13 damage types")
        }

        val weaponAbility = WeaponAbility.from(ability)
        if (weaponAbility == null) {
            errors.add("Ability must be Strength or Dexterity")
        }

        if (magicBonus !in 0..3) {
            errors.add("Magic bonus must be between 0 and 3")
        }

        if (errors.isNotEmpty() || type == null || weaponAbility == null) {
            throw ValidationException(errors)
        }

        return Weapon(
            id = id,
            name = name.trim(),
            damageDice = DamageDice(diceCount, dieSize),
            damageType = type,
            ability = weaponAbility,
            magicBonus = magicBonus,
            proficient = proficient,
        )
    }
}
