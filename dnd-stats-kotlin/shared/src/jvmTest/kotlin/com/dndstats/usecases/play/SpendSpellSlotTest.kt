package com.dndstats.usecases.play

import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Level
import com.dndstats.domain.Name
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Species
import com.dndstats.domain.SpellLevel
import com.dndstats.domain.Timestamp
import com.dndstats.domain.slotsOf
import com.dndstats.domain.spendSlot
import com.dndstats.domain.spent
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

class SpendSpellSlotTest {

    private val store = mockStore()
    private val spendSpellSlot = SpendSpellSlot(store, fixedClock)
    private val id = Uuid.random()
    private val wizard = Character(CharacterDetails(Name("Ilse"), Species("Human"), CharacterClass.WIZARD, Level(1)))

    @Test
    fun `spends a slot`() {
        val saved = store.capturingUpdates(id, wizard)

        assertEquals(SpendSpellSlot.Output.Spent, spendSpellSlot.execute(SpendSpellSlot.Input(id, 1)))
        assertEquals(slotsOf(1 to 1), saved().playState.spentSlots)
    }

    @Test
    fun `reports no slots left without saving`() {
        every { store.get(id) } returns wizard.spendSlot(SpellLevel(1)).spent().spendSlot(SpellLevel(1)).spent()

        assertEquals(SpendSpellSlot.Output.NoSlotsLeft, spendSpellSlot.execute(SpendSpellSlot.Input(id, 1)))
        verify(exactly = 0) { store.record(any(), any(), any()) }
    }

    @Test
    fun `reports a slot level the character does not have`() {
        every { store.get(id) } returns wizard

        assertEquals(SpendSpellSlot.Output.NoSuchSlotLevel, spendSpellSlot.execute(SpendSpellSlot.Input(id, 2)))
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(SpendSpellSlot.Output.NotFound, spendSpellSlot.execute(SpendSpellSlot.Input(id, 1)))
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, wizard)

        spendSpellSlot.execute(SpendSpellSlot.Input(id, 1))

        assertEquals(PlayEvent.SlotSpent(SpellLevel(1)), saved.event)
        assertEquals(Timestamp(1_700_000_000_000), saved.logEntry.at)
        assertEquals(store.get(id)?.playState, saved.logEntry.snapshot)
    }
}
