package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DiceTest {

    @Test
    fun `dice read and average like the rules`() {
        assertEquals("2d6", Dice(2, Die.D6).toString())
        assertEquals(7, Dice(2, Die.D6).average())
        assertEquals(2, Dice(1, Die.D4).average())
    }

    @Test
    fun `parsing collects a bad count and an unsupported die`() {
        assertEquals(Validated.Valid(Dice(1, Die.D20)), Dice.of(1, 20))
        assertEquals(
            Validated.Invalid(listOf(DiceError.CountOutOfRange(1..10), DiceError.UnsupportedDie(Die.entries))),
            Dice.of(0, 7),
        )
        assertEquals(Validated.Invalid(listOf(DiceError.UnsupportedDie(Healing.DICE))), Dice.of(1, 20, Healing.DICE))
    }

    @Test
    fun `dice cannot be constructed with a count outside 1 to 10`() {
        assertFailsWith<IllegalArgumentException> { Dice(11, Die.D6) }
    }

    @Test
    fun `healing cannot use a d20`() {
        assertFailsWith<IllegalArgumentException> { Healing(Dice(1, Die.D20), 0) }
    }
}
