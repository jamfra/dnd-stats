package com.dndstats.usecases.character

import com.dndstats.usecases.mockStore
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class DeleteCharacterTest {

    private val store = mockStore()
    private val deleteCharacter = DeleteCharacter(store)

    @Test
    fun `deletes the character`() {
        val id = Uuid.random()
        every { store.delete(id) } returns true

        assertEquals(DeleteCharacter.Output.Deleted, deleteCharacter.execute(DeleteCharacter.Input(id)))
    }

    @Test
    fun `reports a character that does not exist`() {
        val id = Uuid.random()
        every { store.delete(id) } returns false

        assertEquals(DeleteCharacter.Output.NotFound, deleteCharacter.execute(DeleteCharacter.Input(id)))
    }
}
