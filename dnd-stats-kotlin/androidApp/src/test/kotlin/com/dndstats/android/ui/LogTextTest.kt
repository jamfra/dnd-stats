package com.dndstats.android.ui

import com.dndstats.usecases.combat.Slot
import com.dndstats.usecases.log.LogEvent
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class LogTextTest {

    @Test
    fun `events read as short sentences`() {
        assertEquals("Took 8 damage", LogEvent.Damage(8).text())
        assertEquals("Used Second Wind", LogEvent.FeatureUsed("Second Wind").text())
        assertEquals("Spent a 2nd-level slot", LogEvent.SlotSpent(2).text())
        assertEquals("Used Potion of healing · healed 7", LogEvent.ItemUsed("Potion of healing", 7).text())
        assertEquals("Used Rope", LogEvent.ItemUsed("Rope", null).text())
        assertEquals("Short rest · 1 hit die, healed 8", LogEvent.ShortRested(hitDice = 1, healed = 8).text())
        assertEquals("Short rest · 2 hit dice, healed 12", LogEvent.ShortRested(hitDice = 2, healed = 12).text())
        assertEquals("Concentrating", LogEvent.ConcentrationStarted(null).text())
        assertEquals("Concentrating on Bless", LogEvent.ConcentrationStarted("Bless").text())
        assertEquals("Moved 10 → 15 ft", LogEvent.Moved(10, 15).text())
        assertEquals("Used bonus action", LogEvent.TurnSlotChanged(Slot.BONUS_ACTION, used = true).text())
        assertEquals("Cleared reaction", LogEvent.TurnSlotChanged(Slot.REACTION, used = false).text())
    }
}
