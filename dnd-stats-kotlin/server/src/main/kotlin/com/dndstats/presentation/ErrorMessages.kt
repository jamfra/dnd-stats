package com.dndstats.presentation

import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.WeaponAbilityOption
import com.dndstats.usecases.character.CharacterInputError
import com.dndstats.usecases.weapons.WeaponInputError

fun CharacterInputError.message(): String = when (this) {
    CharacterInputError.NameRequired -> "Name is required"
    is CharacterInputError.NameTooLong -> "Name must be $max characters or fewer"
    is CharacterInputError.SpeciesTooLong -> "Species must be $max characters or fewer"
    CharacterInputError.UnknownClass -> "Class must be one of the ${ClassOption.entries.size} classes"
    is CharacterInputError.LevelOutOfRange -> "Level must be between ${range.first} and ${range.last}"
    is CharacterInputError.AbilityScoreOutOfRange ->
        "${ability.replaceFirstChar { it.uppercase() }} must be between ${range.first} and ${range.last}"
    is CharacterInputError.ArmourClassOverrideOutOfRange -> "Armour class override must be between ${range.first} and ${range.last}"
    is CharacterInputError.SpeedInvalid -> "Speed must be a multiple of $step between ${range.first} and ${range.last}"
}

fun WeaponInputError.message(): String = when (this) {
    WeaponInputError.NameRequired -> "Weapon name is required"
    is WeaponInputError.NameTooLong -> "Weapon name must be $max characters or fewer"
    is WeaponInputError.DiceCountOutOfRange -> "Number of damage dice must be between ${range.first} and ${range.last}"
    is WeaponInputError.UnsupportedDieSize -> "Die size must be one of ${allowed.joinToString(", ")}"
    WeaponInputError.UnknownDamageType -> "Damage type must be one of the ${DamageTypeOption.entries.size} damage types"
    WeaponInputError.UnknownAbility -> "Ability must be ${WeaponAbilityOption.entries.joinToString(" or ") { it.label() }}"
    is WeaponInputError.MagicBonusOutOfRange -> "Magic bonus must be between ${range.first} and ${range.last}"
}
