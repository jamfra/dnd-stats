package com.dndstats.usecases

import com.dndstats.domain.ActionCost
import com.dndstats.domain.Healing
import com.dndstats.domain.Item
import com.dndstats.domain.ItemDraft
import com.dndstats.domain.ItemError
import com.dndstats.domain.Validated
import com.dndstats.domain.mapErrors
import kotlin.uuid.Uuid

data class ItemInput(
    val name: String,
    val count: Int,
    val actionCost: String? = null,
    val healingDiceCount: Int? = null,
    val healingDieSize: Int = Healing.DIE_SIZES.first(),
    val healingBonus: Int = 0,
) {
    companion object {
        val AVAILABLE_ACTION_COSTS: List<String> = ActionCost.entries.map { it.displayName }
        val AVAILABLE_HEALING_DIE_SIZES: List<Int> = Healing.DIE_SIZES
        val COUNT_RANGE: IntRange = Item.COUNT_RANGE
    }

    internal fun toItem(id: Uuid): Validated<Item, ItemInputError> =
        ItemDraft(name, count, actionCost, healingDiceCount, healingDieSize, healingBonus)
            .validate(id)
            .mapErrors { it.toInputError() }
}

sealed interface ItemInputError {
    data object NameRequired : ItemInputError

    data class NameTooLong(val max: Int) : ItemInputError

    data class CountOutOfRange(val range: IntRange) : ItemInputError

    data object UnknownActionCost : ItemInputError

    data class HealingDiceOutOfRange(val range: IntRange) : ItemInputError

    data class UnsupportedHealingDie(val allowed: List<Int>) : ItemInputError

    data class HealingBonusOutOfRange(val range: IntRange) : ItemInputError
}

internal fun ItemError.toInputError(): ItemInputError = when (this) {
    ItemError.NameRequired -> ItemInputError.NameRequired
    is ItemError.NameTooLong -> ItemInputError.NameTooLong(max)
    is ItemError.CountOutOfRange -> ItemInputError.CountOutOfRange(range)
    ItemError.UnknownActionCost -> ItemInputError.UnknownActionCost
    is ItemError.HealingDiceOutOfRange -> ItemInputError.HealingDiceOutOfRange(range)
    is ItemError.UnsupportedHealingDie -> ItemInputError.UnsupportedHealingDie(allowed)
    is ItemError.HealingBonusOutOfRange -> ItemInputError.HealingBonusOutOfRange(range)
}
