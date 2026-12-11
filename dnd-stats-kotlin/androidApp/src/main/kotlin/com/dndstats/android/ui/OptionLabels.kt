package com.dndstats.android.ui

import com.dndstats.usecases.AbilityOption
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.RechargeOption
import com.dndstats.usecases.UsesOption
import com.dndstats.usecases.WeaponAbilityOption

fun ActionCostOption.label(): String = when (this) {
    ActionCostOption.ACTION -> "Action"
    ActionCostOption.BONUS_ACTION -> "Bonus action"
    ActionCostOption.REACTION -> "Reaction"
    ActionCostOption.FREE -> "Free"
}

fun UsesOption.label(): String = when (this) {
    UsesOption.FIXED -> "Fixed"
    UsesOption.CHARACTER_LEVEL -> "Level"
    UsesOption.ABILITY_MODIFIER -> "Ability modifier"
}

fun RechargeOption.label(): String = when (this) {
    RechargeOption.SHORT_REST -> "Short rest"
    RechargeOption.LONG_REST -> "Long rest"
}

fun AbilityOption.label(): String = when (this) {
    AbilityOption.STRENGTH -> "Strength"
    AbilityOption.DEXTERITY -> "Dexterity"
    AbilityOption.CONSTITUTION -> "Constitution"
    AbilityOption.INTELLIGENCE -> "Intelligence"
    AbilityOption.WISDOM -> "Wisdom"
    AbilityOption.CHARISMA -> "Charisma"
}

fun DamageTypeOption.label(): String = name.lowercase()

fun WeaponAbilityOption.label(): String = when (this) {
    WeaponAbilityOption.STRENGTH -> "Strength"
    WeaponAbilityOption.DEXTERITY -> "Dexterity"
}

fun ClassOption.label(): String = name.lowercase().replaceFirstChar { it.uppercase() }
