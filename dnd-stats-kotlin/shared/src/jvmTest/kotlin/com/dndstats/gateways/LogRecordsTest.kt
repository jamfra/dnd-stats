package com.dndstats.gateways

import com.dndstats.domain.HitPoints
import com.dndstats.domain.PlayState
import com.dndstats.domain.Vitality
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class LogRecordsTest {

    private val rope = Uuid.parse("00000000-0000-0000-0000-0000000000c1")
    private val torch = Uuid.parse("00000000-0000-0000-0000-0000000000c2")

    @Test
    fun `a snapshot round trips with its item counts`() {
        val state = PlayState(vitality = Vitality(damageTaken = HitPoints(3)), itemCounts = mapOf(rope to 2))

        assertEquals(state, snapshot(state.toSnapshotJson()))
    }

    @Test
    fun `older snapshots that stored empty items still load`() {
        val stored = """
            {"damageTaken":0,"temporaryHitPoints":0,"conditions":[],"exhaustionLevel":0,"concentrating":false,
            "concentrationLabel":null,"spentUses":{},"combat":null,"spentSlots":{},"spentHitDice":0,"session":1,
            "itemCounts":{"$rope":2,"$torch":0}}
        """.trimIndent()

        assertEquals(mapOf(rope to 2), snapshot(stored).itemCounts)
    }
}
