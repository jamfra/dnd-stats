package com.dndstats.domain

import kotlin.uuid.Uuid

sealed interface FeatureError {
    data class InvalidName(val error: NameError) : FeatureError

    data class FixedUsesOutOfRange(val range: IntRange) : FeatureError
}

data class FeatureDraft(
    val name: String,
    val actionCost: ActionCost,
    val uses: UsesFormula?,
    val recharge: Recharge,
) {
    fun validate(id: Uuid): Validated<Feature, FeatureError> = validate {
        val validName = field(Name.of(name).mapErrors(FeatureError::InvalidName))
        val validUses = required(uses, FeatureError.FixedUsesOutOfRange(UsesFormula.Fixed.RANGE))
        build { Feature(id, validName(), actionCost, validUses(), recharge) }
    }
}
