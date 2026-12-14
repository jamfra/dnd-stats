package com.dndstats.usecases.combat

import com.dndstats.domain.Combat
import com.dndstats.domain.TurnSlot

enum class Slot { ACTION, BONUS_ACTION, REACTION }

sealed interface MovementInputError {
    data class Invalid(val max: Int, val step: Int) : MovementInputError
}

data class CombatState(
    val round: Int,
    val actionUsed: Boolean,
    val bonusUsed: Boolean,
    val reactionUsed: Boolean,
    val feetMoved: Int,
)

internal fun Slot.toDomain(): TurnSlot = when (this) {
    Slot.ACTION -> TurnSlot.ACTION
    Slot.BONUS_ACTION -> TurnSlot.BONUS_ACTION
    Slot.REACTION -> TurnSlot.REACTION
}

internal fun TurnSlot.toSlot(): Slot = when (this) {
    TurnSlot.ACTION -> Slot.ACTION
    TurnSlot.BONUS_ACTION -> Slot.BONUS_ACTION
    TurnSlot.REACTION -> Slot.REACTION
}

internal fun Combat.toState() =
    CombatState(round, isUsed(TurnSlot.ACTION), isUsed(TurnSlot.BONUS_ACTION), isUsed(TurnSlot.REACTION), feetMoved.value)
