package com.dndstats.usecases.items

import com.dndstats.domain.itemCount
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.potionInput
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.test.assertIs
import kotlin.uuid.Uuid

class AddItemTest {

    private val store = mockStore()
    private val addItem = AddItem(store)
    private val id = Uuid.random()

    @Test
    fun `adds a valid item with a new id`() {
        val saved = store.capturingUpdates(id, ariaForPlay)

        val output = assertIs<AddItem.Output.Added>(addItem.execute(AddItem.Input(id, potionInput)))

        assertEquals(output.itemId, saved().items.single().id)
        assertEquals(2, saved().itemCount(saved().items.single()))
    }

    @Test
    fun `reports every invalid field without saving`() {
        assertEquals(
            AddItem.Output.Invalid(listOf(ItemInputError.NameRequired, ItemInputError.CountOutOfRange(0..999))),
            addItem.execute(AddItem.Input(id, potionInput.copy(name = "", count = -1))),
        )
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(AddItem.Output.CharacterNotFound, addItem.execute(AddItem.Input(id, potionInput)))
    }
}
