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

class AddConditionTest {

    private val store = mockStore()
    private val addCondition = AddCondition(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `adds a condition by display name`() {
        val saved = store.capturingUpdates(id, ariaForPlay)

        assertEquals(AddCondition.Output.Applied, addCondition.execute(AddCondition.Input(id, "Poisoned")))
        assertEquals(setOf(Condition.POISONED), saved().playState.conditions)
    }

    @Test
    fun `adding an active condition succeeds without logging`() {
        store.capturingUpdates(id, ariaForPlay.addCondition(Condition.PRONE))

        assertEquals(AddCondition.Output.Applied, addCondition.execute(AddCondition.Input(id, "prone")))
        verify(exactly = 0) { store.record(any(), any(), any()) }
    }

    @Test
    fun `rejects an unknown condition without loading the character`() {
        assertEquals(
            AddCondition.Output.Invalid(listOf(ConditionInputError.UnknownCondition)),
            addCondition.execute(AddCondition.Input(id, "Sleepy")),
        )
        verify(exactly = 0) { store.get(any()) }
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(AddCondition.Output.NotFound, addCondition.execute(AddCondition.Input(id, "Poisoned")))
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, ariaForPlay)

        addCondition.execute(AddCondition.Input(id, "Poisoned"))

        assertEquals(PlayEvent.ConditionAdded(Condition.POISONED), saved.event)
        assertEquals(Timestamp(1_700_000_000_000), saved.logEntry.at)
        assertEquals(store.get(id)?.playState, saved.logEntry.snapshot)
    }
}
