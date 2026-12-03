package com.dndstats.usecases

import com.dndstats.domain.Character
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.uuid.Uuid

class DeleteWeaponTest {

    private val store = mockk<CharacterStore>()
    private val deleteWeapon = DeleteWeapon(store)
    private val characterId = Uuid.random()
    private val sword = weaponWithId(Uuid.random(), "Sword")
    private val bow = weaponWithId(Uuid.random(), "Bow")

    @Test
    fun `removes only the requested weapon`() {
        val captured = slot<Character>()
        every { store.get(characterId) } returns characterWith(sword, bow)
        every { store.update(characterId, capture(captured)) } returns true

        deleteWeapon.execute(DeleteWeapon.Input(characterId, sword.id))

        assertEquals(listOf(bow), captured.captured.weapons())
    }

    @Test
    fun `throws WeaponNotFoundException for unknown weapon`() {
        every { store.get(characterId) } returns characterWith(bow)

        assertThrows<WeaponNotFoundException> {
            deleteWeapon.execute(DeleteWeapon.Input(characterId, sword.id))
        }
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `throws CharacterNotFoundException when character is deleted before the update`() {
        every { store.get(characterId) } returns characterWith(sword)
        every { store.update(characterId, any()) } returns false

        assertThrows<CharacterNotFoundException> {
            deleteWeapon.execute(DeleteWeapon.Input(characterId, sword.id))
        }
    }
}
