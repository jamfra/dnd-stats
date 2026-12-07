package com.dndstats.domain

fun Character.startCombat(): Character = withPlayState(playState.copy(combat = Combat()))

fun Character.endCombat(): Character = withPlayState(playState.copy(combat = null))

fun Character.startTurn(): Character? = playState.combat?.let { withPlayState(playState.copy(combat = it.nextTurn())) }

fun Character.withSlot(slot: TurnSlot, used: Boolean): Character? =
    playState.combat?.let { withPlayState(playState.copy(combat = it.withSlot(slot, used))) }

fun Character.withMovement(feet: Int): Validated<Character, MovementError>? {
    val combat = playState.combat ?: return null
    val speed = details().speed
    if (feet !in 0..speed || feet % CharacterDetails.SPEED_STEP != 0) {
        return Validated.Invalid(listOf(MovementError.Invalid(speed, CharacterDetails.SPEED_STEP)))
    }
    return Validated.Valid(withPlayState(playState.copy(combat = combat.copy(feetMoved = feet))))
}

sealed interface Tick {
    data class Ticked(val character: Character) : Tick

    data object SlotSpent : Tick
}

fun Character.tick(cost: ActionCost): Tick {
    val combat = playState.combat
    val slot = cost.slot
    return when {
        combat == null || slot == null -> Tick.Ticked(this)
        combat.isUsed(slot) -> Tick.SlotSpent
        else -> Tick.Ticked(withPlayState(playState.copy(combat = combat.withSlot(slot, true))))
    }
}
