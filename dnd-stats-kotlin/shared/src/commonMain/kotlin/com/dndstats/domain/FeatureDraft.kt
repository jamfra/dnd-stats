package com.dndstats.domain

import kotlin.uuid.Uuid

sealed interface FeatureError {
    data class InvalidName(val error: NameError) : FeatureError

    data class FixedUsesOutOfRange(val range: IntRange) : FeatureError
}

enum class UsesKind { FIXED, CHARACTER_LEVEL, ABILITY_MODIFIER }

data class FeatureDraft(
    val name: String,
    val actionCost: ActionCost,
    val uses: UsesKind,
    val fixedUses: Int,
    val ability: ScoreName,
    val recharge: Recharge,
) {
    fun validate(id: Uuid): Validated<Feature, FeatureError> = validate {
        val validName = field(Name.of(name).mapErrors(FeatureError::InvalidName))
        val validUses = required(formula(), FeatureError.FixedUsesOutOfRange(UsesFormula.Fixed.RANGE))
        build { Feature(id, validName(), actionCost, validUses(), recharge) }
    }

    private fun formula(): UsesFormula? = when (uses) {
        UsesKind.FIXED -> UsesFormula.Fixed.parse(fixedUses)
        UsesKind.CHARACTER_LEVEL -> UsesFormula.CharacterLevel
        UsesKind.ABILITY_MODIFIER -> UsesFormula.AbilityModifier(ability)
    }
}
