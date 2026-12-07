package com.dndstats.usecases

import com.dndstats.domain.PlayEvent
import com.dndstats.domain.snapshot
import com.dndstats.domain.startCombat
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class EndCombatTest {

    private val store = mockk<CharacterStore>()
    private val useCase = EndCombat(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `changes the combat state`() {
        val saved = store.capturingUpdates(id, ariaForPlay.startCombat())

        assertEquals(EndCombat.Output.Ended, useCase.execute(EndCombat.Input(id)))
        assertEquals(null, saved().playState.combat)
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(EndCombat.Output.NotFound, useCase.execute(EndCombat.Input(id)))
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, ariaForPlay.startCombat())

        useCase.execute(EndCombat.Input(id))

        assertEquals(PlayEvent.CombatEnded, saved.event)
        assertEquals(1_700_000_000_000, saved.logEntry.at)
        assertEquals(store.get(id)?.snapshot(), saved.logEntry.snapshot)
    }
}
