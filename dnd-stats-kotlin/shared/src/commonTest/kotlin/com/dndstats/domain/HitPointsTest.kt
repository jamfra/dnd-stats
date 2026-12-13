package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class HitPointsTest {

    @Test
    fun `hit points are never negative`() {
        assertFailsWith<IllegalArgumentException> { HitPoints(-1) }
        assertEquals(HitPoints.ZERO, HitPoints(3) - HitPoints(5))
        assertEquals(HitPoints.ZERO, HitPoints(3) - HitPointAmount(5))
    }

    @Test
    fun `hit points add and subtract amounts`() {
        assertEquals(HitPoints(8), HitPoints(5) + HitPointAmount(3))
        assertEquals(HitPoints(2), HitPoints(5) - HitPointAmount(3))
        assertEquals(HitPoints(7), HitPoints(4) + HitPoints(3))
    }
}
