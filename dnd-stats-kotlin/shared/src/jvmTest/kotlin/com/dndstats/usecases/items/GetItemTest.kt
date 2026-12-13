package com.dndstats.usecases.items

import com.dndstats.domain.addItem
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.potion
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class GetItemTest {

    private val store = mockStore()
    private val getItem = GetItem(store)
    private val id = Uuid.random()

    @Test
    fun `finds an item and the character's name`() {
        every { store.get(id) } returns ariaForPlay.addItem(potion, count = 2)

        val found = getItem.execute(GetItem.Input(id, potion.id)) as GetItem.Output.Found

        assertEquals("Potion of healing", found.item.name)
        assertEquals(2, found.item.count)
        assertEquals("Aria", found.characterName)
    }

    @Test
    fun `reports an unknown item or character`() {
        every { store.get(id) } returns ariaForPlay
        assertEquals(GetItem.Output.ItemNotFound, getItem.execute(GetItem.Input(id, potion.id)))

        every { store.get(id) } returns null
        assertEquals(GetItem.Output.CharacterNotFound, getItem.execute(GetItem.Input(id, potion.id)))
    }
}
