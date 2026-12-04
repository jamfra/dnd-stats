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

        private const val MAX_NAME_LENGTH = 50
        private val DICE_COUNT_RANGE = 1..10
        private val MAGIC_BONUS_RANGE = 0..3
    }

    internal fun toWeapon(id: Uuid): Weapon {
        val errors = mutableListOf<String>()

        if (name.isBlank()) {
            errors.add("Weapon name is required")
        } else if (name.trim().length > MAX_NAME_LENGTH) {
            errors.add("Weapon name must be $MAX_NAME_LENGTH characters or fewer")
        }

        if (diceCount !in DICE_COUNT_RANGE) {
            errors.add("Number of damage dice must be between ${DICE_COUNT_RANGE.first} and ${DICE_COUNT_RANGE.last}")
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

        if (magicBonus !in MAGIC_BONUS_RANGE) {
            errors.add("Magic bonus must be between ${MAGIC_BONUS_RANGE.first} and ${MAGIC_BONUS_RANGE.last}")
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
