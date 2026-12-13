package com.dndstats.usecases.weapons

import com.dndstats.usecases.characterWith
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.weaponWithId
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class GetWeaponTest {

    private val store = mockStore()
    private val getWeapon = GetWeapon(store)
    private val characterId = Uuid.random()
    private val sword = weaponWithId(Uuid.random(), "Sword")

    @Test
    fun `finds a weapon with its attack numbers and the character's name`() {
        val character = characterWith(sword)
        every { store.get(characterId) } returns character

        val output = getWeapon.execute(GetWeapon.Input(characterId, sword.id))

        val found = output as GetWeapon.Output.Found
        assertEquals("Sword", found.weapon.name)
        assertEquals(sword.id, found.weapon.id)
        assertEquals(character.details.name.value, found.characterName)
    }

    @Test
    fun `reports an unknown weapon or character`() {
        every { store.get(characterId) } returns characterWith()
        assertEquals(GetWeapon.Output.WeaponNotFound, getWeapon.execute(GetWeapon.Input(characterId, sword.id)))

        every { store.get(characterId) } returns null
        assertEquals(GetWeapon.Output.CharacterNotFound, getWeapon.execute(GetWeapon.Input(characterId, sword.id)))
    }
}
