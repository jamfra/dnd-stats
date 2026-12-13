package com.dndstats.domain

fun Character.startCombat(): Character = withPlayState(playState.copy(combat = Combat()))

fun Character.endCombat(): Character = withPlayState(playState.copy(combat = null))

sealed interface CombatChange {
    data class Changed(val character: Character) : CombatChange

    data object NotInCombat : CombatChange
}

fun Character.startTurn(): CombatChange = changeCombat { it.nextTurn() }

fun Character.withSlot(slot: TurnSlot, used: Boolean): CombatChange = changeCombat { it.withSlot(slot, used) }

private fun Character.changeCombat(change: (Combat) -> Combat): CombatChange {
    val combat = playState.combat ?: return CombatChange.NotInCombat
    return CombatChange.Changed(withPlayState(playState.copy(combat = change(combat))))
}

sealed interface Movement {
    data class Moved(val character: Character) : Movement

    data class Invalid(val error: MovementError) : Movement

    data object NotInCombat : Movement
}

fun Character.withMovement(feet: Int): Movement {
    val combat = playState.combat ?: return Movement.NotInCombat
    val speed = details.speed
    if (feet !in 0..speed || feet % CharacterDetails.SPEED_STEP != 0) {
        return Movement.Invalid(MovementError.Invalid(speed, CharacterDetails.SPEED_STEP))
    }
    return Movement.Moved(withPlayState(playState.copy(combat = combat.copy(feetMoved = feet))))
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
