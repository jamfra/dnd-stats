package com.dndstats.usecases.combat

import com.dndstats.domain.PlayEvent
import com.dndstats.domain.TurnSlot
import com.dndstats.domain.startCombat
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.logEntry
import com.dndstats.usecases.mockStore
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class SetTurnSlotTest {

    private val store = mockStore()
    private val setTurnSlot = SetTurnSlot(store)
    private val id = Uuid.random()

    @Test
    fun `marks a slot used`() {
        val saved = store.capturingUpdates(id, ariaForPlay.startCombat())

        assertEquals(SetTurnSlot.Output.Applied, setTurnSlot.execute(SetTurnSlot.Input(id, Slot.BONUS_ACTION, true)))
        assertEquals(true, saved().playState.combat?.isUsed(TurnSlot.BONUS_ACTION))
    }

    @Test
    fun `logs the slot change so it can be undone`() {
        val saved = store.capturingUpdates(id, ariaForPlay.startCombat())

        setTurnSlot.execute(SetTurnSlot.Input(id, Slot.REACTION, true))

        assertEquals(PlayEvent.TurnSlotChanged(TurnSlot.REACTION, true), saved.event)
        assertEquals(false, saved.logEntry.snapshot?.combat?.isUsed(TurnSlot.REACTION))
    }

    @Test
    fun `reports when not in combat`() {
        every { store.get(id) } returns ariaForPlay

        assertEquals(SetTurnSlot.Output.NotInCombat, setTurnSlot.execute(SetTurnSlot.Input(id, Slot.ACTION, true)))
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(SetTurnSlot.Output.NotFound, setTurnSlot.execute(SetTurnSlot.Input(id, Slot.ACTION, true)))
    }
}
