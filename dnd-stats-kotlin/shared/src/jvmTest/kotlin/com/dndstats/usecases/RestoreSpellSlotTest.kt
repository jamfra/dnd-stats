package com.dndstats.usecases

import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.spendSlot
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class RestoreSpellSlotTest {

    private val store = mockk<CharacterStore>()
    private val restoreSpellSlot = RestoreSpellSlot(store)
    private val id = Uuid.random()
    private val wizard = Character(CharacterDetails("Ilse", "Human", CharacterClass.WIZARD, 1))

    @Test
    fun `restores a slot`() {
        val saved = store.capturingUpdates(id, checkNotNull(wizard.spendSlot(1)))

        assertEquals(RestoreSpellSlot.Output.Restored, restoreSpellSlot.execute(RestoreSpellSlot.Input(id, 1)))
        assertTrue(saved().playState.spentSlots.isEmpty())
    }

    @Test
    fun `restoring at max changes nothing`() {
        val saved = store.capturingUpdates(id, wizard)

        assertEquals(RestoreSpellSlot.Output.Restored, restoreSpellSlot.execute(RestoreSpellSlot.Input(id, 1)))
        assertTrue(saved().playState.spentSlots.isEmpty())
    }

    @Test
    fun `reports a slot level the character does not have`() {
        every { store.get(id) } returns wizard

        assertEquals(RestoreSpellSlot.Output.NoSuchSlotLevel, restoreSpellSlot.execute(RestoreSpellSlot.Input(id, 9)))
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(RestoreSpellSlot.Output.NotFound, restoreSpellSlot.execute(RestoreSpellSlot.Input(id, 1)))
    }
}
