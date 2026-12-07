package com.dndstats.android.ui

import com.dndstats.usecases.CharacterInput
import com.dndstats.usecases.CharacterInputError
import com.dndstats.usecases.ConditionInputError
import com.dndstats.usecases.HitPointInputError
import com.dndstats.usecases.WeaponInput
import com.dndstats.usecases.WeaponInputError
import kotlin.uuid.Uuid

const val UNEXPECTED_ERROR = "An unexpected error occurred"
const val WEAPON_NOT_FOUND = "Weapon not found"

fun characterNotFound(id: Uuid) = "No character with id: $id"

fun CharacterInputError.message(): String = when (this) {
    CharacterInputError.NameRequired -> "Name is required"
    is CharacterInputError.NameTooLong -> "Name must be $max characters or fewer"
    is CharacterInputError.SpeciesTooLong -> "Species must be $max characters or fewer"
    CharacterInputError.UnknownClass -> "Class must be one of the ${CharacterInput.AVAILABLE_CLASSES.size} classes"
    is CharacterInputError.LevelOutOfRange -> "Level must be between ${range.first} and ${range.last}"
    is CharacterInputError.AbilityScoreOutOfRange ->
        "${ability.replaceFirstChar { it.uppercase() }} must be between ${range.first} and ${range.last}"
    is CharacterInputError.ArmourClassOverrideOutOfRange -> "Armour class override must be between ${range.first} and ${range.last}"
}

fun WeaponInputError.message(): String = when (this) {
    WeaponInputError.NameRequired -> "Weapon name is required"
    is WeaponInputError.NameTooLong -> "Weapon name must be $max characters or fewer"
    is WeaponInputError.DiceCountOutOfRange -> "Number of damage dice must be between ${range.first} and ${range.last}"
    is WeaponInputError.UnsupportedDieSize -> "Die size must be one of ${allowed.joinToString(", ")}"
    WeaponInputError.UnknownDamageType -> "Damage type must be one of the ${WeaponInput.AVAILABLE_DAMAGE_TYPES.size} damage types"
    WeaponInputError.UnknownAbility -> "Ability must be ${WeaponInput.AVAILABLE_ABILITIES.joinToString(" or ")}"
    is WeaponInputError.MagicBonusOutOfRange -> "Magic bonus must be between ${range.first} and ${range.last}"
}

fun HitPointInputError.message(): String = when (this) {
    HitPointInputError.NotPositive -> "Enter a whole number of 1 or more"
}

fun ConditionInputError.message(): String = when (this) {
    ConditionInputError.UnknownCondition -> "Unknown condition"
    is ConditionInputError.ExhaustionOutOfRange -> "Exhaustion must be between ${range.first} and ${range.last}"
    is ConditionInputError.ConcentrationLabelTooLong -> "Concentration label must be $max characters or fewer"
}
