package com.dndstats.usecases

import com.dndstats.domain.startCombat
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class EndCombatTest {

    private val store = mockk<CharacterStore>()
    private val useCase = EndCombat(store)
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
}
