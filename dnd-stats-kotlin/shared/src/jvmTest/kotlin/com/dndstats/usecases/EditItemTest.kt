package com.dndstats.usecases

import com.dndstats.domain.addItem
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class EditItemTest {

    private val store = mockk<CharacterStore>()
    private val editItem = EditItem(store)
    private val id = Uuid.random()

    @Test
    fun `replaces the item`() {
        val saved = store.capturingUpdates(id, ariaForPlay.addItem(potion))

        assertEquals(EditItem.Output.Edited, editItem.execute(EditItem.Input(id, potion.id, potionInput.copy(count = 5))))
        assertEquals(5, saved().items.single().count)
    }

    @Test
    fun `rejects invalid input`() {
        assertEquals(
            EditItem.Output.Invalid(listOf(ItemInputError.UnknownActionCost)),
            editItem.execute(EditItem.Input(id, potion.id, potionInput.copy(actionCost = "Whenever"))),
        )
    }

    @Test
    fun `reports an unknown item or character`() {
        every { store.get(id) } returns ariaForPlay
        assertEquals(EditItem.Output.ItemNotFound, editItem.execute(EditItem.Input(id, potion.id, potionInput)))

        every { store.get(id) } returns null
        assertEquals(EditItem.Output.CharacterNotFound, editItem.execute(EditItem.Input(id, potion.id, potionInput)))
    }
}
