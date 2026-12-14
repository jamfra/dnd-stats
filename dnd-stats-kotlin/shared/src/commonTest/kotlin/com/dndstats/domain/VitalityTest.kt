package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class VitalityTest {

    private val max = HitPoints(10)

    @Test
    fun `damage drains temporary hit points first and stops at max`() {
        val shielded = Vitality(temporaryHitPoints = HitPoints(3))

        assertEquals(Vitality(damageTaken = HitPoints(2)), shielded.takeDamage(HitPointAmount(5), max))
        assertEquals(Vitality(damageTaken = max), shielded.takeDamage(HitPointAmount(50), max))
    }

    @Test
    fun `healing never takes damage below zero`() {
        assertEquals(Vitality(), Vitality(damageTaken = HitPoints(4)).heal(HitPointAmount(9)))
    }

    @Test
    fun `temporary hit points keep the larger amount`() {
        val shielded = Vitality(temporaryHitPoints = HitPoints(5))

        assertEquals(shielded, shielded.gainTemporaryHitPoints(HitPointAmount(3)))
        assertEquals(Vitality(temporaryHitPoints = HitPoints(7)), shielded.gainTemporaryHitPoints(HitPointAmount(7)))
    }

    @Test
    fun `spending hit dice heals by each roll`() {
        val hurt = Vitality(damageTaken = HitPoints(8))

        assertEquals(Vitality(damageTaken = HitPoints(1), spentHitDice = 2), hurt.spendHitDice(listOf(HitPoints(3), HitPoints(4))))
    }

    @Test
    fun `a long rest clears hit points and recovers half the level in hit dice, at least one`() {
        val worn = Vitality(damageTaken = HitPoints(6), temporaryHitPoints = HitPoints(2), spentHitDice = 5)

        assertEquals(Vitality(spentHitDice = 2), worn.longRest(Level(6)))
        assertEquals(Vitality(), Vitality(spentHitDice = 1).longRest(Level(1)))
    }

    @Test
    fun `fitting caps damage at max and spent hit dice at level`() {
        val over = Vitality(damageTaken = HitPoints(30), spentHitDice = 4)

        assertEquals(Vitality(damageTaken = max, spentHitDice = 2), over.fittedTo(max, Level(2)))
    }

    @Test
    fun `spent hit dice cannot be negative`() {
        assertFailsWith<IllegalArgumentException> { Vitality(spentHitDice = -1) }
    }
}
