package com.dndstats.usecases.items

import com.dndstats.domain.DiceError
import com.dndstats.domain.Healing
import com.dndstats.domain.Item
import com.dndstats.domain.ItemDraft
import com.dndstats.domain.ItemError
import com.dndstats.domain.NameError
import com.dndstats.domain.Validated
import com.dndstats.domain.mapErrors
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.toDomain
import kotlin.uuid.Uuid

data class ItemInput(
    val name: String,
    val count: Int,
    val actionCost: ActionCostOption? = null,
    val healingDiceCount: Int? = null,
    val healingDieSize: Int = Healing.DICE.first().sides,
    val healingBonus: Int = 0,
) {
    companion object {
        val AVAILABLE_HEALING_DIE_SIZES: List<Int> = Healing.DICE.map { it.sides }
        val COUNT_RANGE: IntRange = Item.COUNT_RANGE
    }

    internal fun toItem(id: Uuid): Validated<Item, ItemInputError> =
        ItemDraft(name, count, actionCost?.toDomain(), healingDiceCount, healingDieSize, healingBonus)
            .validate(id)
            .mapErrors { it.toInputError() }
}

sealed interface ItemInputError {
    data object NameRequired : ItemInputError

    data class NameTooLong(val max: Int) : ItemInputError

    data class CountOutOfRange(val range: IntRange) : ItemInputError

    data class HealingDiceOutOfRange(val range: IntRange) : ItemInputError

    data class UnsupportedHealingDie(val allowed: List<Int>) : ItemInputError

    data class HealingBonusOutOfRange(val range: IntRange) : ItemInputError
}

internal fun ItemError.toInputError(): ItemInputError = when (this) {
    is ItemError.InvalidName -> when (error) {
        NameError.Required -> ItemInputError.NameRequired
        is NameError.TooLong -> ItemInputError.NameTooLong(error.max)
    }
    is ItemError.CountOutOfRange -> ItemInputError.CountOutOfRange(range)
    is ItemError.InvalidHealingDice -> when (error) {
        is DiceError.CountOutOfRange -> ItemInputError.HealingDiceOutOfRange(error.range)
        is DiceError.UnsupportedDie -> ItemInputError.UnsupportedHealingDie(error.allowed.map { it.sides })
    }
    is ItemError.HealingBonusOutOfRange -> ItemInputError.HealingBonusOutOfRange(range)
}
