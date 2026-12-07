package com.dndstats.usecases

import com.dndstats.domain.Combat
import com.dndstats.domain.TurnSlot
import com.dndstats.domain.startCombat
import com.dndstats.domain.withSlot
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class StartTurnTest {

    private val store = mockk<CharacterStore>()
    private val startTurn = StartTurn(store)
    private val id = Uuid.random()

    @Test
    fun `advances the round and resets the slots`() {
        val saved = store.capturingUpdates(id, checkNotNull(ariaForPlay.startCombat().withSlot(TurnSlot.REACTION, true)))

        assertEquals(StartTurn.Output.Started, startTurn.execute(StartTurn.Input(id)))
        assertEquals(Combat(round = 2), saved().playState.combat)
    }

    @Test
    fun `reports when not in combat`() {
        every { store.get(id) } returns ariaForPlay

        assertEquals(StartTurn.Output.NotInCombat, startTurn.execute(StartTurn.Input(id)))
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(StartTurn.Output.NotFound, startTurn.execute(StartTurn.Input(id)))
    }
}
