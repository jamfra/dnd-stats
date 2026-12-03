package com.dndstats.usecases

import com.dndstats.domain.Character
import com.dndstats.domain.DamageDice
import com.dndstats.domain.DamageType
import com.dndstats.domain.WeaponAbility
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.uuid.Uuid

class EditWeaponTest {

    private val store = mockk<CharacterStore>()
    private val editWeapon = EditWeapon(store)
    private val characterId = Uuid.random()
    private val swordId = Uuid.random()
    private val bow = weaponWithId(Uuid.random(), "Bow")

    @Test
    fun `replaces the weapon in place keeping its id`() {
        val captured = slot<Character>()
        every { store.get(characterId) } returns characterWith(weaponWithId(swordId), bow)
        every { store.update(characterId, capture(captured)) } returns true

        editWeapon.execute(
            EditWeapon.Input(
                characterId,
                swordId,
                WeaponInput("Greatsword", 2, 6, "Slashing", "Dexterity", 3, false),
            )
        )

        val weapons = captured.captured.weapons()
        assertEquals(listOf(swordId, bow.id), weapons.map { it.id })
        val edited = weapons[0]
        assertEquals("Greatsword", edited.name)
        assertEquals(DamageDice(2, 6), edited.damageDice)
        assertEquals(DamageType.SLASHING, edited.damageType)
        assertEquals(WeaponAbility.DEXTERITY, edited.ability)
        assertEquals(3, edited.magicBonus)
        assertFalse(edited.proficient)
    }

    @Test
    fun `throws WeaponNotFoundException for unknown weapon`() {
        every { store.get(characterId) } returns characterWith(bow)

        assertThrows<WeaponNotFoundException> {
            editWeapon.execute(EditWeapon.Input(characterId, swordId, validWeaponInput))
        }
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `validates input before saving`() {
        every { store.get(characterId) } returns characterWith(weaponWithId(swordId))

        assertThrows<ValidationException> {
            editWeapon.execute(EditWeapon.Input(characterId, swordId, validWeaponInput.copy(magicBonus = 5)))
        }
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `throws CharacterNotFoundException when character is deleted before the update`() {
        every { store.get(characterId) } returns characterWith(weaponWithId(swordId, "Sword"))
        every { store.update(characterId, any()) } returns false

        assertThrows<CharacterNotFoundException> {
            editWeapon.execute(EditWeapon.Input(characterId, swordId, validWeaponInput))
        }
    }
}
