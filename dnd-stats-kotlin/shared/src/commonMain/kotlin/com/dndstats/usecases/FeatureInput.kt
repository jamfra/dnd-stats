package com.dndstats.usecases

import com.dndstats.domain.ActionCost
import com.dndstats.domain.Feature
import com.dndstats.domain.FeatureDraft
import com.dndstats.domain.FeatureError
import com.dndstats.domain.Recharge
import com.dndstats.domain.ScoreName
import com.dndstats.domain.UsesKind
import com.dndstats.domain.Validated
import com.dndstats.domain.mapErrors
import kotlin.uuid.Uuid

data class FeatureInput(
    val name: String,
    val actionCost: String,
    val uses: String,
    val fixedUses: Int,
    val ability: String,
    val recharge: String,
) {
    companion object {
        val AVAILABLE_ACTION_COSTS: List<String> = ActionCost.entries.map { it.displayName }
        val AVAILABLE_USES: List<String> = UsesKind.entries.map { it.displayName }
        val USES_FIXED: String = UsesKind.FIXED.displayName
        val USES_ABILITY_MODIFIER: String = UsesKind.ABILITY_MODIFIER.displayName
        val AVAILABLE_ABILITIES: List<String> = ScoreName.entries.map { it.displayName }
        val AVAILABLE_RECHARGES: List<String> = Recharge.entries.map { it.displayName }
    }

    internal fun toFeature(id: Uuid): Validated<Feature, FeatureInputError> =
        FeatureDraft(name, actionCost, uses, fixedUses, ability, recharge)
            .validate(id)
            .mapErrors { it.toInputError() }
}

sealed interface FeatureInputError {
    data object NameRequired : FeatureInputError

    data class NameTooLong(val max: Int) : FeatureInputError

    data object UnknownActionCost : FeatureInputError

    data object UnknownUses : FeatureInputError

    data class FixedUsesOutOfRange(val range: IntRange) : FeatureInputError

    data object UnknownAbility : FeatureInputError

    data object UnknownRecharge : FeatureInputError
}

internal fun FeatureError.toInputError(): FeatureInputError = when (this) {
    FeatureError.NameRequired -> FeatureInputError.NameRequired
    is FeatureError.NameTooLong -> FeatureInputError.NameTooLong(max)
    FeatureError.UnknownActionCost -> FeatureInputError.UnknownActionCost
    FeatureError.UnknownUses -> FeatureInputError.UnknownUses
    is FeatureError.FixedUsesOutOfRange -> FeatureInputError.FixedUsesOutOfRange(range)
    FeatureError.UnknownAbility -> FeatureInputError.UnknownAbility
    FeatureError.UnknownRecharge -> FeatureInputError.UnknownRecharge
}
