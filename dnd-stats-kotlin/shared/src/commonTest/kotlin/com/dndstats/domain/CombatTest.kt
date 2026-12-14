package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class CombatTest {

    private val fighter =
        Character(CharacterDetails(Name("Brakka"), Species("Dwarf"), CharacterClass.FIGHTER, Level(5), speed = Feet(25)))

    private fun inCombat() = fighter.startCombat()

    @Test
    fun `combat state rejects invalid bounds`() {
        assertFailsWith<IllegalArgumentException> { Combat(round = 0) }
        assertFailsWith<IllegalArgumentException> { fighter.withPlayState(PlayState(combat = Combat(feetMoved = Feet(30)))) }
    }

    @Test
    fun `starting combat begins round 1 with fresh slots and ending it clears the state`() {
        assertEquals(Combat(round = 1), inCombat().playState.combat)
        assertNull(inCombat().endCombat().playState.combat)
    }

    @Test
    fun `starting a turn advances the round and resets slots and movement`() {
        val spent = inCombat().withSlot(TurnSlot.ACTION, true).changed().withSlot(TurnSlot.REACTION, true).changed()
        val moved = spent.withMovement(15).moved()

        assertEquals(Combat(round = 2), moved.startTurn().changed().playState.combat)
        assertEquals(CombatChange.NotInCombat, fighter.startTurn())
    }

    @Test
    fun `slots can be toggled by hand only in combat`() {
        val used = inCombat().withSlot(TurnSlot.BONUS_ACTION, true).changed()
        assertEquals(true, used.playState.combat?.isUsed(TurnSlot.BONUS_ACTION))
        assertEquals(false, used.withSlot(TurnSlot.BONUS_ACTION, false).changed().playState.combat?.isUsed(TurnSlot.BONUS_ACTION))
        assertEquals(CombatChange.NotInCombat, fighter.withSlot(TurnSlot.ACTION, true))
    }

    @Test
    fun `movement stays between 0 and speed in steps of 5`() {
        assertEquals(25, inCombat().withMovement(25).moved().playState.combat?.feetMoved?.value)
        assertEquals(Movement.Invalid(MovementError.Invalid(Feet(25))), inCombat().withMovement(30))
        assertEquals(Movement.Invalid(MovementError.Invalid(Feet(25))), inCombat().withMovement(-5))
        assertEquals(Movement.Invalid(MovementError.Invalid(Feet(25))), inCombat().withMovement(12))
        assertEquals(Movement.NotInCombat, fighter.withMovement(5))
    }

    @Test
    fun `lowering speed clamps the distance moved`() {
        val moved = inCombat().withMovement(25).moved()

        val slowed = moved.withDetails(moved.details.copy(speed = Feet(10)))

        assertEquals(Feet(10), slowed.playState.combat?.feetMoved)
    }

    @Test
    fun `taking an action marks its slot and free actions cost nothing`() {
        val combat = inCombat()
        fun taken(cost: ActionCost) = assertIs<ActionAttempt.Taken>(combat.takeAction(cost)).character.playState.combat
        assertEquals(setOf(TurnSlot.ACTION), taken(ActionCost.ACTION)?.usedSlots)
        assertEquals(setOf(TurnSlot.BONUS_ACTION), taken(ActionCost.BONUS_ACTION)?.usedSlots)
        assertEquals(setOf(TurnSlot.REACTION), taken(ActionCost.REACTION)?.usedSlots)
        assertEquals(Combat(), assertIs<ActionAttempt.Taken>(combat.takeAction(ActionCost.FREE)).character.playState.combat)
    }

    @Test
    fun `taking an action with a used slot is refused and outside combat costs nothing`() {
        val spent = inCombat().withSlot(TurnSlot.ACTION, true).changed()
        assertEquals(ActionAttempt.SlotAlreadyUsed, spent.takeAction(ActionCost.ACTION))
        assertEquals(ActionAttempt.Taken(fighter), fighter.takeAction(ActionCost.ACTION))
    }

    @Test
    fun `combat survives adding features`() {
        val feature =
            Feature(Uuid.random(), Name("Second Wind"), ActionCost.BONUS_ACTION, UsesFormula.Fixed(1), Recharge.SHORT_REST)
        assertEquals(Combat(), inCombat().addFeature(feature).playState.combat)
    }
}
