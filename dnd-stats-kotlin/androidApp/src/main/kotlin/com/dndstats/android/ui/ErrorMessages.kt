package com.dndstats.android.ui

import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.WeaponAbilityOption
import com.dndstats.usecases.character.CharacterInputError
import com.dndstats.usecases.combat.MovementInputError
import com.dndstats.usecases.features.FeatureInputError
import com.dndstats.usecases.items.ItemInputError
import com.dndstats.usecases.play.ConditionInputError
import com.dndstats.usecases.play.HitPointInputError
import com.dndstats.usecases.rest.RestInputError
import com.dndstats.usecases.weapons.WeaponInputError
import kotlin.uuid.Uuid

const val UNEXPECTED_ERROR = "An unexpected error occurred"
const val WEAPON_NOT_FOUND = "Weapon not found"
const val FEATURE_NOT_FOUND = "Feature not found"
const val SLOT_NOT_FOUND = "No spell slots at that level"
const val ITEM_NOT_FOUND = "Item not found"
const val SLOT_ALREADY_USED = "That action is already used this turn"
const val NO_HIT_DICE_LEFT = "Not enough hit dice left"
const val NO_USES_LEFT = "No uses left"
const val NO_SLOTS_LEFT = "No spell slots left at that level"
const val NONE_LEFT = "None left"
const val ITEM_NOT_USABLE = "This item can't be used"

fun noneLeft(item: String) = "No $item left"

fun characterNotFound(id: Uuid) = "No character with id: $id"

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

fun HitPointInputError.message(): String = when (this) {
    HitPointInputError.NotPositive -> "Enter a whole number of 1 or more"
}

fun ConditionInputError.message(): String = when (this) {
    ConditionInputError.UnknownCondition -> "Unknown condition"
    is ConditionInputError.ExhaustionOutOfRange -> "Exhaustion must be between ${range.first} and ${range.last}"
    is ConditionInputError.ConcentrationLabelTooLong -> "Concentration label must be $max characters or fewer"
}

fun FeatureInputError.message(): String = when (this) {
    FeatureInputError.NameRequired -> "Feature name is required"
    is FeatureInputError.NameTooLong -> "Feature name must be $max characters or fewer"
    is FeatureInputError.FixedUsesOutOfRange -> "Uses must be between ${range.first} and ${range.last}"
}

fun MovementInputError.message(): String = when (this) {
    is MovementInputError.Invalid -> "Movement must be a multiple of $step between 0 and $max ft"
}

fun ItemInputError.message(): String = when (this) {
    ItemInputError.NameRequired -> "Item name is required"
    is ItemInputError.NameTooLong -> "Item name must be $max characters or fewer"
    is ItemInputError.CountOutOfRange -> "Count must be between ${range.first} and ${range.last}"
    is ItemInputError.HealingDiceOutOfRange -> "Healing dice must be between ${range.first} and ${range.last}"
    is ItemInputError.UnsupportedHealingDie -> "Healing die must be one of ${allowed.joinToString(", ") { "d$it" }}"
    is ItemInputError.HealingBonusOutOfRange -> "Healing bonus must be between ${range.first} and ${range.last}"
}

fun RestInputError.message(): String = when (this) {
    is RestInputError.RollOutOfRange -> "Hit die ${index + 1} must be between ${range.first} and ${range.last}"
}
