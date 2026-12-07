package com.dndstats.usecases

import com.dndstats.domain.addItem
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class DeleteItemTest {

    private val store = mockk<CharacterStore>()
    private val deleteItem = DeleteItem(store)
    private val id = Uuid.random()

    @Test
    fun `deletes the item`() {
        val saved = store.capturingUpdates(id, ariaForPlay.addItem(potion))

        assertEquals(DeleteItem.Output.Deleted, deleteItem.execute(DeleteItem.Input(id, potion.id)))
        assertTrue(saved().items.isEmpty())
    }

    @Test
    fun `reports an unknown item or character`() {
        every { store.get(id) } returns ariaForPlay
        assertEquals(DeleteItem.Output.ItemNotFound, deleteItem.execute(DeleteItem.Input(id, potion.id)))

        every { store.get(id) } returns null
        assertEquals(DeleteItem.Output.CharacterNotFound, deleteItem.execute(DeleteItem.Input(id, potion.id)))
    }
}
