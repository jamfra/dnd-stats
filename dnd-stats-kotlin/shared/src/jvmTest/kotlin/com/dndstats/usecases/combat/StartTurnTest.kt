package com.dndstats.usecases.combat

import com.dndstats.domain.Combat
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Timestamp
import com.dndstats.domain.TurnSlot
import com.dndstats.domain.changed
import com.dndstats.domain.startCombat
import com.dndstats.domain.withSlot
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.fixedClock
import com.dndstats.usecases.logEntry
import com.dndstats.usecases.mockStore
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class StartTurnTest {

    private val store = mockStore()
    private val startTurn = StartTurn(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `advances the round and resets the slots`() {
        val saved = store.capturingUpdates(id, ariaForPlay.startCombat().withSlot(TurnSlot.REACTION, true).changed())

        assertEquals(StartTurn.Output.Started, startTurn.execute(StartTurn.Input(id)))
        assertEquals(Combat(round = 2), saved().playState.combat)
    }

    @Test
    fun `reports when not in combat`() {
        every { store.get(id) } returns ariaForPlay

        assertEquals(StartTurn.Output.NotInCombat, startTurn.execute(StartTurn.Input(id)))
        verify(exactly = 0) { store.record(any(), any(), any()) }
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(StartTurn.Output.NotFound, startTurn.execute(StartTurn.Input(id)))
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, ariaForPlay.startCombat())

        startTurn.execute(StartTurn.Input(id))

        assertEquals(PlayEvent.TurnStarted(2), saved.event)
        assertEquals(Timestamp(1_700_000_000_000), saved.logEntry.at)
        assertEquals(store.get(id)?.playState, saved.logEntry.snapshot)
    }
}
