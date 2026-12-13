package com.dndstats.usecases.play

import com.dndstats.domain.ExhaustionLevel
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

class SetExhaustionLevelTest {

    private val store = mockStore()
    private val setExhaustionLevel = SetExhaustionLevel(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `sets the exhaustion level`() {
        val saved = store.capturingUpdates(id, ariaForPlay)

        assertEquals(SetExhaustionLevel.Output.Applied, setExhaustionLevel.execute(SetExhaustionLevel.Input(id, 3)))
        assertEquals(ExhaustionLevel(3), saved().playState.exhaustionLevel)
    }

    @Test
    fun `rejects a level outside 0 to 6`() {
        assertEquals(
            SetExhaustionLevel.Output.Invalid(listOf(ConditionInputError.ExhaustionOutOfRange(0..6))),
            setExhaustionLevel.execute(SetExhaustionLevel.Input(id, 7)),
        )
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(SetExhaustionLevel.Output.NotFound, setExhaustionLevel.execute(SetExhaustionLevel.Input(id, 1)))
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, ariaForPlay)

        setExhaustionLevel.execute(SetExhaustionLevel.Input(id, 2))

        assertEquals(PlayEvent.ExhaustionChanged(ExhaustionLevel(0), ExhaustionLevel(2)), saved.event)
        assertEquals(Timestamp(1_700_000_000_000), saved.logEntry.at)
        assertEquals(store.get(id)?.playState, saved.logEntry.snapshot)
    }
}
