package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SpellSlotTablesTest {

    private fun slots(type: CasterType, level: Int) = SpellSlotTables.slots(type, Level(level)).mapKeys { it.key.value }

    @Test
    fun `full casters follow the standard table`() {
        assertEquals(mapOf(1 to 2), slots(CasterType.FULL, 1))
        assertEquals(mapOf(1 to 3), slots(CasterType.FULL, 2))
        assertEquals(mapOf(1 to 4, 2 to 2), slots(CasterType.FULL, 3))
        assertEquals(mapOf(1 to 4, 2 to 3, 3 to 2), slots(CasterType.FULL, 5))
        assertEquals(mapOf(1 to 4, 2 to 3, 3 to 3, 4 to 3, 5 to 1), slots(CasterType.FULL, 9))
        assertEquals(mapOf(1 to 4, 2 to 3, 3 to 3, 4 to 3, 5 to 2, 6 to 1), slots(CasterType.FULL, 11))
        assertEquals(mapOf(1 to 4, 2 to 3, 3 to 3, 4 to 3, 5 to 2, 6 to 1, 7 to 1, 8 to 1, 9 to 1), slots(CasterType.FULL, 17))
        assertEquals(mapOf(1 to 4, 2 to 3, 3 to 3, 4 to 3, 5 to 3, 6 to 2, 7 to 2, 8 to 1, 9 to 1), slots(CasterType.FULL, 20))
    }

    @Test
    fun `half casters have no slots at level 1 and follow the half-caster table`() {
        assertEquals(emptyMap(), slots(CasterType.HALF, 1))
        assertEquals(mapOf(1 to 2), slots(CasterType.HALF, 2))
        assertEquals(mapOf(1 to 3), slots(CasterType.HALF, 3))
        assertEquals(mapOf(1 to 4, 2 to 2), slots(CasterType.HALF, 5))
        assertEquals(mapOf(1 to 4, 2 to 3, 3 to 2), slots(CasterType.HALF, 9))
        assertEquals(mapOf(1 to 4, 2 to 3, 3 to 3), slots(CasterType.HALF, 11))
        assertEquals(mapOf(1 to 4, 2 to 3, 3 to 3, 4 to 3, 5 to 1), slots(CasterType.HALF, 17))
        assertEquals(mapOf(1 to 4, 2 to 3, 3 to 3, 4 to 3, 5 to 2), slots(CasterType.HALF, 20))
    }

    @Test
    fun `warlock pact slots share one slot level`() {
        assertEquals(mapOf(1 to 1), slots(CasterType.PACT, 1))
        assertEquals(mapOf(1 to 2), slots(CasterType.PACT, 2))
        assertEquals(mapOf(2 to 2), slots(CasterType.PACT, 3))
        assertEquals(mapOf(3 to 2), slots(CasterType.PACT, 5))
        assertEquals(mapOf(5 to 2), slots(CasterType.PACT, 9))
        assertEquals(mapOf(5 to 3), slots(CasterType.PACT, 11))
        assertEquals(mapOf(5 to 4), slots(CasterType.PACT, 17))
        assertEquals(mapOf(5 to 4), slots(CasterType.PACT, 20))
    }

    @Test
    fun `non-casters have no slots and levels must be in range`() {
        assertEquals(emptyMap(), slots(CasterType.NONE, 20))
        assertFailsWith<IllegalArgumentException> { slots(CasterType.FULL, 21) }
    }
}
