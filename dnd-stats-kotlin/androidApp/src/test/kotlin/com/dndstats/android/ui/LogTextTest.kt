package com.dndstats.android.ui

import com.dndstats.usecases.combat.Slot
import com.dndstats.usecases.log.LogEvent
import com.dndstats.usecases.log.LogEventKind
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class LogTextTest {

    @Test
    fun `every event kind has text`() {
        LogEventKind.entries.forEach { LogEvent(it, name = "x", amount = 1, from = 1, to = 2).text() }
    }

    @Test
    fun `events read as short sentences`() {
        assertEquals("Took 8 damage", LogEvent(LogEventKind.DAMAGE, amount = 8).text())
        assertEquals("Used Second Wind", LogEvent(LogEventKind.FEATURE_USED, name = "Second Wind").text())
        assertEquals("Spent a 2nd-level slot", LogEvent(LogEventKind.SLOT_SPENT, amount = 2).text())
        assertEquals("Used Potion of healing · healed 7", LogEvent(LogEventKind.ITEM_USED, name = "Potion of healing", amount = 7).text())
        assertEquals("Short rest · 1 hit die, healed 8", LogEvent(LogEventKind.SHORT_REST, amount = 8, from = 1).text())
        assertEquals("Concentrating", LogEvent(LogEventKind.CONCENTRATION_STARTED).text())
        assertEquals("Moved 10 → 15 ft", LogEvent(LogEventKind.MOVED, from = 10, to = 15).text())
        assertEquals("Used bonus action", LogEvent(LogEventKind.TURN_SLOT_USED, slot = Slot.BONUS_ACTION).text())
        assertEquals("Cleared reaction", LogEvent(LogEventKind.TURN_SLOT_CLEARED, slot = Slot.REACTION).text())
    }
}
