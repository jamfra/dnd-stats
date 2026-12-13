package com.dndstats.usecases.play

import com.dndstats.domain.Concentration
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Timestamp
import com.dndstats.domain.startConcentrating
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.fixedClock
import com.dndstats.usecases.logEntry
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.play
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class StopConcentratingTest {

    private val store = mockStore()
    private val stopConcentrating = StopConcentrating(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `stops concentrating`() {
        val saved = store.capturingUpdates(id, ariaForPlay.startConcentrating(Concentration("Bless")))

        assertEquals(StopConcentrating.Output.Applied, stopConcentrating.execute(StopConcentrating.Input(id)))
        assertNull(saved().playState.concentration)
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(StopConcentrating.Output.NotFound, stopConcentrating.execute(StopConcentrating.Input(id)))
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, ariaForPlay.startConcentrating(Concentration("Bless")))

        stopConcentrating.execute(StopConcentrating.Input(id))

        assertEquals(PlayEvent.ConcentrationStopped, saved.event)
        assertEquals(Timestamp(1_700_000_000_000), saved.logEntry.at)
        assertEquals(store.get(id)?.playState, saved.logEntry.snapshot)
    }
}
