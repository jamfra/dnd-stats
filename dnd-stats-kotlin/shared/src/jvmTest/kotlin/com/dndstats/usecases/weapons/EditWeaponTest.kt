package com.dndstats.usecases.weapons

import com.dndstats.domain.Character
import com.dndstats.domain.DamageType
import com.dndstats.domain.Dice
import com.dndstats.domain.Die
import com.dndstats.domain.WeaponAbility
import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.WeaponAbilityOption
import com.dndstats.usecases.characterWith
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.validWeaponInput
import com.dndstats.usecases.weaponWithId
import io.mockk.every
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class EditWeaponTest {

    private val store = mockStore()
    private val editWeapon = EditWeapon(store)
    private val characterId = Uuid.random()
    private val swordId = Uuid.random()
    private val bow = weaponWithId(Uuid.random(), "Bow")

    @Test
    fun `replaces the weapon in place keeping its id`() {
        val captured = slot<Character>()
        every { store.get(characterId) } returns characterWith(weaponWithId(swordId), bow)
        every { store.update(characterId, capture(captured)) } returns true

        val output = editWeapon.execute(
            EditWeapon.Input(
                characterId,
                swordId,
                WeaponInput("Greatsword", 2, 6, DamageTypeOption.SLASHING, WeaponAbilityOption.DEXTERITY, 3, false)
            ),
        )

        assertEquals(EditWeapon.Output.Edited, output)
        val weapons = captured.captured.weapons
        assertEquals(listOf(swordId, bow.id), weapons.map { it.id })
        val edited = weapons[0]
        assertEquals("Greatsword", edited.name.value)
        assertEquals(Dice(2, Die.D6), edited.damageDice)
        assertEquals(DamageType.SLASHING, edited.damageType)
        assertEquals(WeaponAbility.DEXTERITY, edited.ability)
        assertEquals(3, edited.magicBonus)
        assertFalse(edited.proficient)
    }

    @Test
    fun `reports an unknown weapon without saving`() {
        every { store.get(characterId) } returns characterWith(bow)

        assertEquals(
            EditWeapon.Output.WeaponNotFound,
            editWeapon.execute(EditWeapon.Input(characterId, swordId, validWeaponInput))
        )
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(characterId) } returns null

        assertEquals(
            EditWeapon.Output.CharacterNotFound,
            editWeapon.execute(EditWeapon.Input(characterId, swordId, validWeaponInput))
        )
    }

    @Test
    fun `reports invalid input without touching the store`() {
        val output = editWeapon.execute(EditWeapon.Input(characterId, swordId, validWeaponInput.copy(magicBonus = 5)))

        assertEquals(EditWeapon.Output.Invalid(listOf(WeaponInputError.MagicBonusOutOfRange(0..3))), output)
        verify(exactly = 0) { store.get(any()) }
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `reports character not found when it is deleted before the update`() {
        every { store.get(characterId) } returns characterWith(weaponWithId(swordId, "Sword"))
        every { store.update(characterId, any()) } returns false

        assertEquals(
            EditWeapon.Output.CharacterNotFound,
            editWeapon.execute(EditWeapon.Input(characterId, swordId, validWeaponInput))
        )
    }
}
