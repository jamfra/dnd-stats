package com.dndstats.usecases.combat

import com.dndstats.domain.Combat
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Timestamp
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.fixedClock
import com.dndstats.usecases.logEntry
import com.dndstats.usecases.mockStore
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class StartCombatTest {

    private val store = mockStore()
    private val useCase = StartCombat(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `changes the combat state`() {
        val saved = store.capturingUpdates(id, ariaForPlay)

        assertEquals(StartCombat.Output.Started, useCase.execute(StartCombat.Input(id)))
        assertEquals(Combat(), saved().playState.combat)
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(StartCombat.Output.NotFound, useCase.execute(StartCombat.Input(id)))
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, ariaForPlay)

        useCase.execute(StartCombat.Input(id))

        assertEquals(PlayEvent.CombatStarted, saved.event)
        assertEquals(Timestamp(1_700_000_000_000), saved.logEntry.at)
        assertEquals(store.get(id)?.playState, saved.logEntry.snapshot)
    }
}
