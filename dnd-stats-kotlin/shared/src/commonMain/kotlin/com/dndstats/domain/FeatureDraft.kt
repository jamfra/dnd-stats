package com.dndstats.domain

import kotlin.uuid.Uuid

sealed interface FeatureError {
    data object NameRequired : FeatureError

    data class NameTooLong(val max: Int) : FeatureError

    data class FixedUsesOutOfRange(val range: IntRange) : FeatureError
}

data class FeatureDraft(
    val name: String,
    val actionCost: ActionCost,
    val uses: UsesKind,
    val fixedUses: Int,
    val ability: ScoreName,
    val recharge: Recharge,
) {
    fun validate(id: Uuid): Validated<Feature, FeatureError> {
        val trimmedName = name.trim()
        val formula = formula()
        val errors = buildList {
            when {
                trimmedName.isEmpty() -> add(FeatureError.NameRequired)
                trimmedName.length > Feature.MAX_NAME_LENGTH -> add(FeatureError.NameTooLong(Feature.MAX_NAME_LENGTH))
            }
            if (formula == null) add(FeatureError.FixedUsesOutOfRange(UsesFormula.Fixed.RANGE))
        }
        if (errors.isNotEmpty()) return Validated.Invalid(errors)
        return Validated.Valid(Feature(id, trimmedName, actionCost, checkNotNull(formula), recharge))
    }

    private fun formula(): UsesFormula? = when (uses) {
        UsesKind.FIXED -> if (fixedUses in UsesFormula.Fixed.RANGE) UsesFormula.Fixed(fixedUses) else null
        UsesKind.CHARACTER_LEVEL -> UsesFormula.CharacterLevel
        UsesKind.ABILITY_MODIFIER -> UsesFormula.AbilityModifier(ability)
    }
}
