package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class LevelTest {

    @Test
    fun `the proficiency bonus rises every four levels`() {
        assertEquals(2, Level(1).proficiencyBonus)
        assertEquals(2, Level(4).proficiencyBonus)
        assertEquals(3, Level(5).proficiencyBonus)
        assertEquals(6, Level(20).proficiencyBonus)
    }

    @Test
    fun `levels outside 1 to 20 do not parse and cannot be constructed`() {
        assertEquals(Level(20), Level.parse(20))
        assertNull(Level.parse(0))
        assertNull(Level.parse(21))
        assertFailsWith<IllegalArgumentException> { Level(21) }
    }
}
