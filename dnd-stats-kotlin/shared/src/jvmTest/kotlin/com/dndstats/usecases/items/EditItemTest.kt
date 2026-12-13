package com.dndstats.usecases.items

import com.dndstats.domain.addItem
import com.dndstats.domain.itemCount
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.potion
import com.dndstats.usecases.potionInput
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class EditItemTest {

    private val store = mockStore()
    private val editItem = EditItem(store)
    private val id = Uuid.random()

    @Test
    fun `replaces the item`() {
        val saved = store.capturingUpdates(id, ariaForPlay.addItem(potion, count = 2))

        assertEquals(EditItem.Output.Edited, editItem.execute(EditItem.Input(id, potion.id, potionInput.copy(count = 5))))
        assertEquals(5, saved().itemCount(saved().items.single()))
    }

    @Test
    fun `rejects invalid input`() {
        assertEquals(
            EditItem.Output.Invalid(listOf(ItemInputError.NameRequired)),
            editItem.execute(EditItem.Input(id, potion.id, potionInput.copy(name = ""))),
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
