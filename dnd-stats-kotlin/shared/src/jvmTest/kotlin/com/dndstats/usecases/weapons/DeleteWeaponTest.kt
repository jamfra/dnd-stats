package com.dndstats.usecases.weapons

import com.dndstats.domain.Character
import com.dndstats.usecases.characterWith
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.weaponWithId
import io.mockk.every
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class DeleteWeaponTest {

    private val store = mockStore()
    private val deleteWeapon = DeleteWeapon(store)
    private val characterId = Uuid.random()
    private val sword = weaponWithId(Uuid.random(), "Sword")
    private val bow = weaponWithId(Uuid.random(), "Bow")

    @Test
    fun `removes only the requested weapon`() {
        val captured = slot<Character>()
        every { store.get(characterId) } returns characterWith(sword, bow)
        every { store.update(characterId, capture(captured)) } returns true

        assertEquals(DeleteWeapon.Output.Deleted, deleteWeapon.execute(DeleteWeapon.Input(characterId, sword.id)))
        assertEquals(listOf(bow), captured.captured.weapons)
    }

    @Test
    fun `reports an unknown weapon without saving`() {
        every { store.get(characterId) } returns characterWith(bow)

        assertEquals(
            DeleteWeapon.Output.WeaponNotFound,
            deleteWeapon.execute(DeleteWeapon.Input(characterId, sword.id))
        )
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(characterId) } returns null

        assertEquals(
            DeleteWeapon.Output.CharacterNotFound,
            deleteWeapon.execute(DeleteWeapon.Input(characterId, sword.id))
        )
    }

    @Test
    fun `reports character not found when it is deleted before the update`() {
        every { store.get(characterId) } returns characterWith(sword)
        every { store.update(characterId, any()) } returns false

        assertEquals(
            DeleteWeapon.Output.CharacterNotFound,
            deleteWeapon.execute(DeleteWeapon.Input(characterId, sword.id))
        )
    }
}
