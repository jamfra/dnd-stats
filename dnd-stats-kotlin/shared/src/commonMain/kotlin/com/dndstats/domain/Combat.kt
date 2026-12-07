package com.dndstats.domain

enum class TurnSlot { ACTION, BONUS_ACTION, REACTION }

data class Combat(
    val round: Int = 1,
    val actionUsed: Boolean = false,
    val bonusUsed: Boolean = false,
    val reactionUsed: Boolean = false,
    val feetMoved: Int = 0,
) {
    init {
        require(round >= 1) { "Round must be at least 1: $round" }
        require(feetMoved >= 0 && feetMoved % CharacterDetails.SPEED_STEP == 0) { "Invalid feet moved: $feetMoved" }
    }

    fun isUsed(slot: TurnSlot): Boolean = when (slot) {
        TurnSlot.ACTION -> actionUsed
        TurnSlot.BONUS_ACTION -> bonusUsed
        TurnSlot.REACTION -> reactionUsed
    }

    fun withSlot(slot: TurnSlot, used: Boolean): Combat = when (slot) {
        TurnSlot.ACTION -> copy(actionUsed = used)
        TurnSlot.BONUS_ACTION -> copy(bonusUsed = used)
        TurnSlot.REACTION -> copy(reactionUsed = used)
    }

    fun nextTurn(): Combat = Combat(round = round + 1)
}

sealed interface MovementError {
    data class Invalid(val max: Int, val step: Int) : MovementError
}

val ActionCost.slot: TurnSlot?
    get() = when (this) {
        ActionCost.ACTION -> TurnSlot.ACTION
        ActionCost.BONUS_ACTION -> TurnSlot.BONUS_ACTION
        ActionCost.REACTION -> TurnSlot.REACTION
        ActionCost.FREE -> null
    }
