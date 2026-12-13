package com.dndstats.usecases.combat

import com.dndstats.domain.Feet
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.startCombat
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.logEntry
import com.dndstats.usecases.mockStore
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class SetMovementTest {

    private val store = mockStore()
    private val setMovement = SetMovement(store)
    private val id = Uuid.random()

    @Test
    fun `records the distance moved`() {
        val saved = store.capturingUpdates(id, ariaForPlay.startCombat())

        assertEquals(SetMovement.Output.Applied, setMovement.execute(SetMovement.Input(id, 15)))
        assertEquals(Feet(15), saved().playState.combat?.feetMoved)
    }

    @Test
    fun `logs the move so it can be undone`() {
        val saved = store.capturingUpdates(id, ariaForPlay.startCombat())

        setMovement.execute(SetMovement.Input(id, 15))

        assertEquals(PlayEvent.Moved(Feet(0), Feet(15)), saved.event)
        assertEquals(Feet.ZERO, saved.logEntry.snapshot?.combat?.feetMoved)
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
