package com.dndstats.usecases

import com.dndstats.domain.startCombat
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class SetTurnSlotTest {

    private val store = mockk<CharacterStore>()
    private val setTurnSlot = SetTurnSlot(store)
    private val id = Uuid.random()

    @Test
    fun `marks a slot used`() {
        val saved = store.capturingUpdates(id, ariaForPlay.startCombat())

        assertEquals(SetTurnSlot.Output.Applied, setTurnSlot.execute(SetTurnSlot.Input(id, Slot.BONUS_ACTION, true)))
        assertEquals(true, saved().playState.combat?.bonusUsed)
    }

    @Test
    fun `reports when not in combat`() {
        every { store.get(id) } returns ariaForPlay

        assertEquals(SetTurnSlot.Output.NotInCombat, setTurnSlot.execute(SetTurnSlot.Input(id, Slot.ACTION, true)))
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(SetTurnSlot.Output.NotFound, setTurnSlot.execute(SetTurnSlot.Input(id, Slot.ACTION, true)))
    }
}
