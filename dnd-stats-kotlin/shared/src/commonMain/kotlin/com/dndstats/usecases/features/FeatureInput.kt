package com.dndstats.usecases.features

import com.dndstats.domain.Feature
import com.dndstats.domain.FeatureDraft
import com.dndstats.domain.FeatureError
import com.dndstats.domain.NameError
import com.dndstats.domain.Validated
import com.dndstats.domain.mapErrors
import com.dndstats.usecases.AbilityOption
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.RechargeOption
import com.dndstats.usecases.UsesOption
import com.dndstats.usecases.toDomain
import com.dndstats.usecases.toFormula
import kotlin.uuid.Uuid

data class FeatureInput(
    val name: String,
    val actionCost: ActionCostOption,
    val uses: UsesOption,
    val fixedUses: Int,
    val ability: AbilityOption,
    val recharge: RechargeOption,
) {
    internal fun toFeature(id: Uuid): Validated<Feature, FeatureInputError> =
        FeatureDraft(name, actionCost.toDomain(), uses.toFormula(fixedUses, ability.toDomain()), recharge.toDomain())
            .validate(id)
            .mapErrors { it.toInputError() }
}

sealed interface FeatureInputError {
    data object NameRequired : FeatureInputError

    data class NameTooLong(val max: Int) : FeatureInputError

    data class FixedUsesOutOfRange(val range: IntRange) : FeatureInputError
}

internal fun FeatureError.toInputError(): FeatureInputError = when (this) {
    is FeatureError.InvalidName -> when (error) {
        NameError.Required -> FeatureInputError.NameRequired
        is NameError.TooLong -> FeatureInputError.NameTooLong(error.max)
    }
    is FeatureError.FixedUsesOutOfRange -> FeatureInputError.FixedUsesOutOfRange(range)
}
