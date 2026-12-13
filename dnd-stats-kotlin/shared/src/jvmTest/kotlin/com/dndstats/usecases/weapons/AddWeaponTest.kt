package com.dndstats.usecases.weapons

import com.dndstats.domain.Character
import com.dndstats.domain.DamageType
import com.dndstats.domain.Dice
import com.dndstats.domain.Die
import com.dndstats.domain.WeaponAbility
import com.dndstats.usecases.characterWith
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.validWeaponInput
import com.dndstats.usecases.weaponWithId
import io.mockk.every
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.test.assertIs
import kotlin.uuid.Uuid

class AddWeaponTest {

    private val store = mockStore()
    private val addWeapon = AddWeapon(store)
    private val characterId = Uuid.random()

    @Test
    fun `appends the weapon to the character and returns its id`() {
        val existing = weaponWithId(Uuid.random(), "Dagger")
        val captured = slot<Character>()
        every { store.get(characterId) } returns characterWith(existing)
        every { store.update(characterId, capture(captured)) } returns true

        val output = assertIs<AddWeapon.Output.Added>(
            addWeapon.execute(AddWeapon.Input(characterId, validWeaponInput.copy(name = "  Longsword "))),
        )

        val weapons = captured.captured.weapons
        assertEquals(2, weapons.size)
        assertEquals(existing, weapons[0])
        val added = weapons[1]
        assertEquals(output.weaponId, added.id)
        assertEquals("Longsword", added.name.value)
        assertEquals(Dice(1, Die.D8), added.damageDice)
        assertEquals(DamageType.SLASHING, added.damageType)
        assertEquals(WeaponAbility.STRENGTH, added.ability)
        assertEquals(1, added.magicBonus)
        assertTrue(added.proficient)
    }

    @Test
    fun `reports invalid input as port errors without touching the store`() {
        val output = addWeapon.execute(AddWeapon.Input(characterId, validWeaponInput.copy(name = "", magicBonus = 9)))

        assertEquals(
            AddWeapon.Output.Invalid(
                listOf(WeaponInputError.NameRequired, WeaponInputError.MagicBonusOutOfRange(0..3))
            ),
            output,
        )
        verify(exactly = 0) { store.get(any()) }
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(characterId) } returns null

        assertEquals(
            AddWeapon.Output.CharacterNotFound,
            addWeapon.execute(AddWeapon.Input(characterId, validWeaponInput))
        )
    }

    @Test
    fun `reports character not found when it is deleted before the update`() {
        every { store.get(characterId) } returns characterWith()
        every { store.update(characterId, any()) } returns false

        assertEquals(
            AddWeapon.Output.CharacterNotFound,
            addWeapon.execute(AddWeapon.Input(characterId, validWeaponInput))
        )
    }
}
