package com.dndstats.usecases

import com.dndstats.domain.Combat
import com.dndstats.domain.startCombat
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class StartCombatTest {

    private val store = mockk<CharacterStore>()
    private val useCase = StartCombat(store)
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
}
