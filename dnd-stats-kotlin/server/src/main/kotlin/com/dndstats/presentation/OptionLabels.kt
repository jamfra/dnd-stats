package com.dndstats.presentation

import com.dndstats.usecases.AbilityOption
import com.dndstats.usecases.ClassOption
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

fun ClassOption.label(): String = name.lowercase().replaceFirstChar { it.uppercase() }

fun AbilityOption.label(): String = name.lowercase().replaceFirstChar { it.uppercase() }

fun classOption(value: String): ClassOption? = ClassOption.entries.firstOrNull { it.name.equals(value.trim(), true) }
