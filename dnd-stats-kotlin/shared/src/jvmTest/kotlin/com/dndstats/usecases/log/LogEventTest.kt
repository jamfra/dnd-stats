package com.dndstats.usecases.log

import com.dndstats.domain.HitPoints
import com.dndstats.domain.Name
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.SpellLevel
import com.dndstats.domain.TurnSlot
import com.dndstats.usecases.combat.Slot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LogEventTest {

    @Test
    fun `play events keep their fields when shown in the log`() {
        assertEquals(
            LogEvent.ShortRested(hitDice = 2, healed = 11),
            PlayEvent.ShortRested(hitDice = 2, healed = HitPoints(11)).toLogEvent(),
        )
        assertEquals(LogEvent.SlotSpent(3), PlayEvent.SlotSpent(SpellLevel(3)).toLogEvent())
        assertEquals(LogEvent.ItemUsed("Rope", null), PlayEvent.ItemUsed(Name("Rope"), null).toLogEvent())
        assertEquals(
            LogEvent.TurnSlotChanged(Slot.BONUS_ACTION, used = false),
            PlayEvent.TurnSlotChanged(TurnSlot.BONUS_ACTION, used = false).toLogEvent(),
        )
    }
}
