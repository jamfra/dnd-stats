package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class CombatTest {

    private val fighter =
        Character(CharacterDetails(Name("Brakka"), "Dwarf", CharacterClass.FIGHTER, Level(5), speed = 25))

    private fun inCombat() = fighter.startCombat()

    @Test
    fun `combat state rejects invalid bounds`() {
        assertFailsWith<IllegalArgumentException> { Combat(round = 0) }
        assertFailsWith<IllegalArgumentException> { Combat(feetMoved = -5) }
        assertFailsWith<IllegalArgumentException> { Combat(feetMoved = 7) }
        assertFailsWith<IllegalArgumentException> { fighter.withPlayState(PlayState(combat = Combat(feetMoved = 30))) }
    }

    @Test
    fun `starting combat begins round 1 with fresh slots and ending it clears the state`() {
        assertEquals(Combat(round = 1), inCombat().playState.combat)
        assertNull(inCombat().endCombat().playState.combat)
    }

    @Test
    fun `starting a turn advances the round and resets slots and movement`() {
        val spent =
            checkNotNull(checkNotNull(inCombat().withSlot(TurnSlot.ACTION, true)).withSlot(TurnSlot.REACTION, true))
        val moved = assertIs<Validated.Valid<Character>>(checkNotNull(spent.withMovement(15))).value

        assertEquals(Combat(round = 2), checkNotNull(moved.startTurn()).playState.combat)
        assertNull(fighter.startTurn())
    }

    @Test
    fun `slots can be toggled by hand only in combat`() {
        val used = checkNotNull(inCombat().withSlot(TurnSlot.BONUS_ACTION, true))
        assertEquals(true, used.playState.combat?.bonusUsed)
        assertEquals(false, checkNotNull(used.withSlot(TurnSlot.BONUS_ACTION, false)).playState.combat?.bonusUsed)
        assertNull(fighter.withSlot(TurnSlot.ACTION, true))
    }

    @Test
    fun `movement stays between 0 and speed in steps of 5`() {
        assertEquals(25, assertIs<Validated.Valid<Character>>(checkNotNull(inCombat().withMovement(25))).value.playState.combat?.feetMoved)
        assertEquals(Validated.Invalid(listOf(MovementError.Invalid(25, 5))), inCombat().withMovement(30))
        assertEquals(Validated.Invalid(listOf(MovementError.Invalid(25, 5))), inCombat().withMovement(-5))
        assertEquals(Validated.Invalid(listOf(MovementError.Invalid(25, 5))), inCombat().withMovement(12))
        assertNull(fighter.withMovement(5))
    }

    @Test
    fun `lowering speed clamps the distance moved`() {
        val moved = assertIs<Validated.Valid<Character>>(checkNotNull(inCombat().withMovement(25))).value

        val slowed = moved.withDetails(moved.details.copy(speed = 10))

        assertEquals(10, slowed.playState.combat?.feetMoved)
    }

    @Test
    fun `ticking marks the slot for each action cost and free costs nothing`() {
        val combat = inCombat()
        assertEquals(true, assertIs<Tick.Ticked>(combat.tick(ActionCost.ACTION)).character.playState.combat?.actionUsed)
        assertEquals(true, assertIs<Tick.Ticked>(combat.tick(ActionCost.BONUS_ACTION)).character.playState.combat?.bonusUsed)
        assertEquals(true, assertIs<Tick.Ticked>(combat.tick(ActionCost.REACTION)).character.playState.combat?.reactionUsed)
        assertEquals(Combat(), assertIs<Tick.Ticked>(combat.tick(ActionCost.FREE)).character.playState.combat)
    }

    @Test
    fun `ticking a spent slot reports it and nothing ticks outside combat`() {
        val spent = checkNotNull(inCombat().withSlot(TurnSlot.ACTION, true))
        assertEquals(Tick.SlotSpent, spent.tick(ActionCost.ACTION))
        assertEquals(Tick.Ticked(fighter), fighter.tick(ActionCost.ACTION))
    }

    @Test
    fun `combat survives adding features`() {
        val feature =
            Feature(Uuid.random(), Name("Second Wind"), ActionCost.BONUS_ACTION, UsesFormula.Fixed(1), Recharge.SHORT_REST)
        assertEquals(Combat(), inCombat().addFeature(feature).playState.combat)
    }
}
