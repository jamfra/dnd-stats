package com.dndstats.usecases.play

import com.dndstats.domain.Concentration
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Timestamp
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.fixedClock
import com.dndstats.usecases.logEntry
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.play
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class StartConcentratingTest {

    private val store = mockStore()
    private val startConcentrating = StartConcentrating(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `starts concentrating with a trimmed label`() {
        val saved = store.capturingUpdates(id, ariaForPlay)

        assertEquals(StartConcentrating.Output.Applied, startConcentrating.execute(StartConcentrating.Input(id, " Bless ")))
        assertEquals(Concentration("Bless"), saved().playState.concentration)
    }

    @Test
    fun `starts concentrating without a label`() {
        val saved = store.capturingUpdates(id, ariaForPlay)

        assertEquals(StartConcentrating.Output.Applied, startConcentrating.execute(StartConcentrating.Input(id)))
        assertEquals(Concentration(null), saved().playState.concentration)
    }

    @Test
    fun `rejects a label that is too long`() {
        assertEquals(
            StartConcentrating.Output.Invalid(listOf(ConditionInputError.ConcentrationLabelTooLong(60))),
            startConcentrating.execute(StartConcentrating.Input(id, "x".repeat(61))),
        )
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(StartConcentrating.Output.NotFound, startConcentrating.execute(StartConcentrating.Input(id, "Bless")))
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, ariaForPlay)

        startConcentrating.execute(StartConcentrating.Input(id, "Bless"))

        assertEquals(PlayEvent.ConcentrationStarted(Concentration("Bless")), saved.event)
        assertEquals(Timestamp(1_700_000_000_000), saved.logEntry.at)
        assertEquals(store.get(id)?.playState, saved.logEntry.snapshot)
    }
}
