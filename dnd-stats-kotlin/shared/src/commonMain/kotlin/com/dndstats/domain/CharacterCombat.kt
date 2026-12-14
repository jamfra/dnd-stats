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
    val moved = Feet.parse(feet)?.takeIf { it <= details.speed }
        ?: return Movement.Invalid(MovementError.Invalid(details.speed))
    return Movement.Moved(withPlayState(playState.copy(combat = combat.copy(feetMoved = moved))))
}

sealed interface ActionAttempt {
    data class Taken(val character: Character) : ActionAttempt

    data object SlotAlreadyUsed : ActionAttempt
}

fun Character.takeAction(cost: ActionCost): ActionAttempt {
    val combat = playState.combat
    val slot = cost.slot
    return when {
        combat == null || slot == null -> ActionAttempt.Taken(this)
        combat.isUsed(slot) -> ActionAttempt.SlotAlreadyUsed
        else -> ActionAttempt.Taken(withPlayState(playState.copy(combat = combat.withSlot(slot, true))))
    }
}
