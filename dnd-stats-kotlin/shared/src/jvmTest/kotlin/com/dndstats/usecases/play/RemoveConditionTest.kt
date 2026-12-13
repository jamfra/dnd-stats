package com.dndstats.usecases.play

import com.dndstats.domain.Condition
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Timestamp
import com.dndstats.domain.addCondition
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.fixedClock
import com.dndstats.usecases.logEntry
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.play
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class RemoveConditionTest {

    private val store = mockStore()
    private val removeCondition = RemoveCondition(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `removes an active condition`() {
        val saved = store.capturingUpdates(id, ariaForPlay.addCondition(Condition.POISONED).addCondition(Condition.PRONE))

        assertEquals(RemoveCondition.Output.Applied, removeCondition.execute(RemoveCondition.Input(id, "Poisoned")))
        assertEquals(setOf(Condition.PRONE), saved().playState.conditions)
    }

    @Test
    fun `removing an inactive condition succeeds without logging`() {
        store.capturingUpdates(id, ariaForPlay)

        assertEquals(RemoveCondition.Output.Applied, removeCondition.execute(RemoveCondition.Input(id, "Blinded")))
        verify(exactly = 0) { store.record(any(), any(), any()) }
    }

    @Test
    fun `rejects an unknown condition`() {
        assertEquals(
            RemoveCondition.Output.Invalid(listOf(ConditionInputError.UnknownCondition)),
            removeCondition.execute(RemoveCondition.Input(id, "")),
        )
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(RemoveCondition.Output.NotFound, removeCondition.execute(RemoveCondition.Input(id, "Poisoned")))
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, ariaForPlay.addCondition(Condition.PRONE))

        removeCondition.execute(RemoveCondition.Input(id, "Prone"))

        assertEquals(PlayEvent.ConditionRemoved(Condition.PRONE), saved.event)
        assertEquals(Timestamp(1_700_000_000_000), saved.logEntry.at)
        assertEquals(store.get(id)?.playState, saved.logEntry.snapshot)
    }
}
