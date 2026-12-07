package com.dndstats.usecases

import com.dndstats.domain.startCombat
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class SetMovementTest {

    private val store = mockk<CharacterStore>()
    private val setMovement = SetMovement(store)
    private val id = Uuid.random()

    @Test
    fun `records the distance moved`() {
        val saved = store.capturingUpdates(id, ariaForPlay.startCombat())

        assertEquals(SetMovement.Output.Applied, setMovement.execute(SetMovement.Input(id, 15)))
        assertEquals(15, saved().playState.combat?.feetMoved)
    }

    @Test
    fun `rejects distances past speed or off the 5 ft grid`() {
        every { store.get(id) } returns ariaForPlay.startCombat()

        assertEquals(SetMovement.Output.Invalid(listOf(MovementInputError.Invalid(30, 5))), setMovement.execute(SetMovement.Input(id, 35)))
        assertEquals(SetMovement.Output.Invalid(listOf(MovementInputError.Invalid(30, 5))), setMovement.execute(SetMovement.Input(id, 3)))
    }

    @Test
    fun `reports when not in combat or the character is unknown`() {
        every { store.get(id) } returns ariaForPlay
        assertEquals(SetMovement.Output.NotInCombat, setMovement.execute(SetMovement.Input(id, 5)))

        every { store.get(id) } returns null
        assertEquals(SetMovement.Output.NotFound, setMovement.execute(SetMovement.Input(id, 5)))
    }
}
