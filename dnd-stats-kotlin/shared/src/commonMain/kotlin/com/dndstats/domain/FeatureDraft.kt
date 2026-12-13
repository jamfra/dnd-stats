package com.dndstats.domain

import kotlin.uuid.Uuid

sealed interface FeatureError {
    data class FixedUsesOutOfRange(val range: IntRange) : FeatureError
}

data class FeatureDraft(
    val name: String,
    val actionCost: ActionCost,
    val uses: UsesFormula?,
    val recharge: Recharge,
) {
    fun validate(id: Uuid): Validated<Feature, FeatureError> {
        val validName = Name.of(name)
        val errors = buildList {
            addAll(validName.errorsOrEmpty())
            if (uses == null) add(FeatureError.FixedUsesOutOfRange(UsesFormula.Fixed.RANGE))
        }
        if (uses == null || errors.isNotEmpty()) return Validated.Invalid(errors)
        return Validated.Valid(Feature(id, checkNotNull(validName.valueOrNull()), actionCost, uses, recharge))
    }
}
