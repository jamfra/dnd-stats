package com.dndstats.domain

import kotlin.uuid.Uuid

data class Healing(val diceCount: Int, val dieSize: Int, val bonus: Int) {
    init {
        require(diceCount in DICE_COUNT_RANGE) { "Invalid healing dice count: $diceCount" }
        require(dieSize in DIE_SIZES) { "Invalid healing die: d$dieSize" }
        require(bonus in BONUS_RANGE) { "Invalid healing bonus: $bonus" }
    }

    fun average(): Int = diceCount * (dieSize + 1) / 2 + bonus

    override fun toString(): String = if (bonus == 0) "${diceCount}d$dieSize" else "${diceCount}d$dieSize + $bonus"

    companion object {
        val DICE_COUNT_RANGE = 1..10
        val DIE_SIZES = listOf(4, 6, 8, 10, 12)
        val BONUS_RANGE = 0..20
    }
}

data class Item(
    val id: Uuid,
    val name: String,
    val count: Int,
    val actionCost: ActionCost? = null,
    val healing: Healing? = null,
) {
    init {
        require(name.isNotBlank() && name == name.trim() && name.length <= MAX_NAME_LENGTH) { "Invalid item name: $name" }
        require(count in COUNT_RANGE) { "Invalid item count: $count" }
    }

    companion object {
        const val MAX_NAME_LENGTH = 50
        val COUNT_RANGE = 0..999
    }
}

sealed interface ItemError {
    data object NameRequired : ItemError

    data class NameTooLong(val max: Int) : ItemError

    data class CountOutOfRange(val range: IntRange) : ItemError

    data object UnknownActionCost : ItemError

    data class HealingDiceOutOfRange(val range: IntRange) : ItemError

    data class UnsupportedHealingDie(val allowed: List<Int>) : ItemError

    data class HealingBonusOutOfRange(val range: IntRange) : ItemError
}

data class ItemDraft(
    val name: String,
    val count: Int,
    val actionCost: String?,
    val healingDiceCount: Int?,
    val healingDieSize: Int,
    val healingBonus: Int,
) {
    fun validate(id: Uuid): Validated<Item, ItemError> {
        val trimmedName = name.trim()
        val cost = actionCost?.trim()?.takeIf { it.isNotEmpty() }
        val parsedCost = cost?.let { ActionCost.from(it) }
        val errors = buildList {
            when {
                trimmedName.isEmpty() -> add(ItemError.NameRequired)
                trimmedName.length > Item.MAX_NAME_LENGTH -> add(ItemError.NameTooLong(Item.MAX_NAME_LENGTH))
            }
            if (count !in Item.COUNT_RANGE) add(ItemError.CountOutOfRange(Item.COUNT_RANGE))
            if (cost != null && parsedCost == null) add(ItemError.UnknownActionCost)
            if (healingDiceCount != null) addAll(healingErrors(healingDiceCount))
        }
        if (errors.isNotEmpty()) return Validated.Invalid(errors)
        val healing = healingDiceCount?.let { Healing(it, healingDieSize, healingBonus) }
        return Validated.Valid(Item(id, trimmedName, count, parsedCost, healing))
    }

    private fun healingErrors(diceCount: Int): List<ItemError> = buildList {
        if (diceCount !in Healing.DICE_COUNT_RANGE) add(ItemError.HealingDiceOutOfRange(Healing.DICE_COUNT_RANGE))
        if (healingDieSize !in Healing.DIE_SIZES) add(ItemError.UnsupportedHealingDie(Healing.DIE_SIZES))
        if (healingBonus !in Healing.BONUS_RANGE) add(ItemError.HealingBonusOutOfRange(Healing.BONUS_RANGE))
    }
}
