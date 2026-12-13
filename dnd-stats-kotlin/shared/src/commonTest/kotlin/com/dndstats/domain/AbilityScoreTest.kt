package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class AbilityScoreTest {

    @Test
    fun `the modifier is half the distance from 10, rounded down`() {
        assertEquals(-5, AbilityScore(1).modifier)
        assertEquals(-1, AbilityScore(9).modifier)
        assertEquals(0, AbilityScore(10).modifier)
        assertEquals(0, AbilityScore(11).modifier)
        assertEquals(10, AbilityScore(30).modifier)
    }

    @Test
    fun `adding scores caps at 30`() {
        assertEquals(AbilityScore(17), AbilityScore(15) + AbilityScore(2))
        assertEquals(AbilityScore(30), AbilityScore(29) + AbilityScore(5))
    }

    @Test
    fun `scores outside 1 to 30 do not parse and cannot be constructed`() {
        assertEquals(AbilityScore(1), AbilityScore.parse(1))
        assertNull(AbilityScore.parse(0))
        assertNull(AbilityScore.parse(31))
        assertFailsWith<IllegalArgumentException> { AbilityScore(0) }
    }
}
