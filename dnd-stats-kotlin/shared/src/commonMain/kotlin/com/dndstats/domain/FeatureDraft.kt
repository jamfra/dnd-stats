package com.dndstats.domain

import kotlin.uuid.Uuid

sealed interface FeatureError {
    data object NameRequired : FeatureError

    data class NameTooLong(val max: Int) : FeatureError

    data object UnknownActionCost : FeatureError

    data object UnknownUses : FeatureError

    data class FixedUsesOutOfRange(val range: IntRange) : FeatureError

    data object UnknownAbility : FeatureError

    data object UnknownRecharge : FeatureError
}

data class FeatureDraft(
    val name: String,
    val actionCost: String,
    val uses: String,
    val fixedUses: Int,
    val ability: String,
    val recharge: String,
) {
    fun validate(id: Uuid): Validated<Feature, FeatureError> {
        val trimmedName = name.trim()
        val cost = ActionCost.from(actionCost)
        val rechargeOn = Recharge.from(recharge)
        val (formula, formulaErrors) = formula()
        val errors = buildList {
            when {
                trimmedName.isEmpty() -> add(FeatureError.NameRequired)
                trimmedName.length > Feature.MAX_NAME_LENGTH -> add(FeatureError.NameTooLong(Feature.MAX_NAME_LENGTH))
            }
            if (cost == null) add(FeatureError.UnknownActionCost)
            addAll(formulaErrors)
            if (rechargeOn == null) add(FeatureError.UnknownRecharge)
        }
        if (errors.isNotEmpty()) return Validated.Invalid(errors)
        return Validated.Valid(Feature(id, trimmedName, checkNotNull(cost), checkNotNull(formula), checkNotNull(rechargeOn)))
    }

    private fun formula(): Pair<UsesFormula?, List<FeatureError>> = when (UsesKind.from(uses)) {
        UsesKind.FIXED ->
            if (fixedUses in UsesFormula.Fixed.RANGE) {
                UsesFormula.Fixed(fixedUses) to emptyList()
            } else {
                null to listOf(FeatureError.FixedUsesOutOfRange(UsesFormula.Fixed.RANGE))
            }
        UsesKind.CHARACTER_LEVEL -> UsesFormula.CharacterLevel to emptyList()
        UsesKind.ABILITY_MODIFIER -> {
            val score = ScoreName.entries.firstOrNull {
                it.name.equals(ability.trim(), true) || it.displayName.equals(ability.trim(), true)
            }
            if (score == null) null to listOf(FeatureError.UnknownAbility) else UsesFormula.AbilityModifier(score) to emptyList()
        }
        null -> null to listOf(FeatureError.UnknownUses)
    }
}
