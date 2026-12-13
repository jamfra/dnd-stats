package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class FeetTest {

    @Test
    fun `feet are non-negative multiples of 5`() {
        assertEquals(Feet(0), Feet.parse(0))
        assertEquals(Feet(35), Feet.parse(35))
        assertNull(Feet.parse(-5))
        assertNull(Feet.parse(7))
        assertFailsWith<IllegalArgumentException> { Feet(-5) }
        assertFailsWith<IllegalArgumentException> { Feet(7) }
    }

    @Test
    fun `feet compare by distance`() {
        assertEquals(Feet(10), minOf(Feet(10), Feet(25)))
    }
}
