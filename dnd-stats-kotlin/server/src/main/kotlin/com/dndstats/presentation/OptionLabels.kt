package com.dndstats.presentation

import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.WeaponAbilityOption

fun DamageTypeOption.label(): String = name.lowercase()

fun WeaponAbilityOption.label(): String = when (this) {
    WeaponAbilityOption.STRENGTH -> "Strength"
    WeaponAbilityOption.DEXTERITY -> "Dexterity"
}

fun damageTypeOption(value: String): DamageTypeOption? =
    DamageTypeOption.entries.firstOrNull { it.name.equals(value.trim(), true) }

fun weaponAbilityOption(value: String): WeaponAbilityOption? =
    WeaponAbilityOption.entries.firstOrNull { it.name.equals(value.trim(), true) }
