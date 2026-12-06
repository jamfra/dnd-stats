package com.dndstats.android.ui.components

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class NumberFormatTest {

    @Test
    fun `signed shows a plus for zero and positive values`() {
        assertEquals("+0", signed(0))
        assertEquals("+3", signed(3))
    }

    @Test
    fun `signed uses a real minus sign for negative values`() {
        assertEquals("−1", signed(-1))
    }

    @Test
    fun `damage adds the bonus to the dice with spacing`() {
        assertEquals("1d8 + 4", damage("1d8", 4))
        assertEquals("1d4 − 1", damage("1d4", -1))
        assertEquals("2d6", damage("2d6", 0))
    }
}
