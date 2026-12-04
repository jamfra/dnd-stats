package com.dndstats.usecases

import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class DeleteCharacterTest {

    private val store = mockk<CharacterStore>()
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
