package com.dndstats.domain

import kotlin.uuid.Uuid

data class Healing(val dice: Dice, val bonus: Int) {
    init {
        require(dice.die in DICE) { "Invalid healing die: ${dice.die}" }
        require(bonus in BONUS_RANGE) { "Invalid healing bonus: $bonus" }
    }

    fun average(): Int = dice.average() + bonus

    override fun toString(): String = if (bonus == 0) "$dice" else "$dice + $bonus"

    companion object {
        val DICE = listOf(Die.D4, Die.D6, Die.D8, Die.D10, Die.D12)
        val BONUS_RANGE = 0..20
    }
}

data class Item(
    val id: Uuid,
    val name: Name,
    val actionCost: ActionCost? = null,
    val healing: Healing? = null,
) {
    companion object {
        val COUNT_RANGE = 0..999
    }
}

sealed interface ItemError {
    data class CountOutOfRange(val range: IntRange) : ItemError

    data class HealingBonusOutOfRange(val range: IntRange) : ItemError
}

data class ItemDraft(
    val name: String,
    val count: Int,
    val actionCost: ActionCost?,
    val healingDiceCount: Int?,
    val healingDieSize: Int,
    val healingBonus: Int,
) {
    fun validate(id: Uuid): Validated<Item, ItemError> {
        val validName = Name.of(name)
        val healingDice = healingDiceCount?.let { Dice.of(it, healingDieSize, Healing.DICE) }
        val errors = buildList {
            addAll(validName.errorsOrEmpty())
            if (count !in Item.COUNT_RANGE) add(ItemError.CountOutOfRange(Item.COUNT_RANGE))
            if (healingDice != null) addAll(healingDice.errorsOrEmpty())
            if (healingDice != null && healingBonus !in Healing.BONUS_RANGE) add(ItemError.HealingBonusOutOfRange(Healing.BONUS_RANGE))
        }
        if (errors.isNotEmpty()) return Validated.Invalid(errors)
        val healing = healingDice?.valueOrNull()?.let { Healing(it, healingBonus) }
        return Validated.Valid(Item(id, checkNotNull(validName.valueOrNull()), actionCost, healing))
    }
}
