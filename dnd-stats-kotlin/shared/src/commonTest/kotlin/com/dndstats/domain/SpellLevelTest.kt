package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class SpellLevelTest {

    @Test
    fun `spell levels run from 1 to 9`() {
        assertEquals(SpellLevel(1), SpellLevel.parse(1))
        assertEquals(SpellLevel(9), SpellLevel.parse(9))
        assertNull(SpellLevel.parse(0))
        assertNull(SpellLevel.parse(10))
        assertFailsWith<IllegalArgumentException> { SpellLevel(0) }
    }
}
