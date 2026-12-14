package com.dndstats.domain

enum class TurnSlot { ACTION, BONUS_ACTION, REACTION }

data class Combat(
    val round: Int = 1,
    val usedSlots: Set<TurnSlot> = emptySet(),
    val feetMoved: Feet = Feet.ZERO,
) {
    init {
        require(round >= 1) { "Round must be at least 1: $round" }
    }

    fun isUsed(slot: TurnSlot): Boolean = slot in usedSlots

    fun withSlot(slot: TurnSlot, used: Boolean): Combat = copy(usedSlots = if (used) usedSlots + slot else usedSlots - slot)

    fun nextTurn(): Combat = Combat(round = round + 1)
}

sealed interface MovementError {
    data class Invalid(val max: Feet) : MovementError
}

val ActionCost.slot: TurnSlot?
    get() = when (this) {
        ActionCost.ACTION -> TurnSlot.ACTION
        ActionCost.BONUS_ACTION -> TurnSlot.BONUS_ACTION
        ActionCost.REACTION -> TurnSlot.REACTION
        ActionCost.FREE -> null
    }
