package com.dndstats.usecases

import com.dndstats.domain.Combat
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.snapshot
import com.dndstats.domain.startCombat
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class StartCombatTest {

    private val store = mockk<CharacterStore>()
    private val useCase = StartCombat(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `changes the combat state`() {
        val saved = store.capturingUpdates(id, ariaForPlay.startCombat())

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
        assertEquals(1_700_000_000_000, saved.logEntry.at)
        assertEquals(store.get(id)?.snapshot(), saved.logEntry.snapshot)
    }
}
