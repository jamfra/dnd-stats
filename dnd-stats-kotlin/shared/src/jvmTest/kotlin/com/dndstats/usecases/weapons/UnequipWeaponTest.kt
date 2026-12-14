package com.dndstats.usecases.weapons

import com.dndstats.domain.Character
import com.dndstats.domain.equip
import com.dndstats.domain.equipped
import com.dndstats.domain.equippedWeapon
import com.dndstats.usecases.characterWith
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.weaponWithId
import io.mockk.every
import io.mockk.slot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class UnequipWeaponTest {

    private val store = mockStore()
    private val unequipWeapon = UnequipWeapon(store)
    private val characterId = Uuid.random()
    private val sword = weaponWithId(Uuid.random(), "Sword")

    @Test
    fun `unequips the equipped weapon and keeps it carried`() {
        val captured = slot<Character>()
        every { store.get(characterId) } returns characterWith(sword).equip(sword.id).equipped()
        every { store.update(characterId, capture(captured)) } returns true

        assertEquals(UnequipWeapon.Output.Unequipped, unequipWeapon.execute(UnequipWeapon.Input(characterId)))
        assertNull(captured.captured.equippedWeapon())
        assertEquals(listOf(sword), captured.captured.weapons)
    }

    @Test
    fun `succeeds when nothing is equipped`() {
        every { store.get(characterId) } returns characterWith(sword)
        every { store.update(characterId, any()) } returns true

        assertEquals(UnequipWeapon.Output.Unequipped, unequipWeapon.execute(UnequipWeapon.Input(characterId)))
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(characterId) } returns null

        assertEquals(UnequipWeapon.Output.CharacterNotFound, unequipWeapon.execute(UnequipWeapon.Input(characterId)))
    }

    @Test
    fun `reports character not found when it is deleted before the update`() {
        every { store.get(characterId) } returns characterWith(sword)
        every { store.update(characterId, any()) } returns false

        assertEquals(UnequipWeapon.Output.CharacterNotFound, unequipWeapon.execute(UnequipWeapon.Input(characterId)))
    }
}
