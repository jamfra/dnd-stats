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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.uuid.Uuid

class AddWeaponTest {

    private val store = mockk<CharacterStore>()
    private val addWeapon = AddWeapon(store)
    private val characterId = Uuid.random()

    private fun rejects(input: WeaponInput, errorFragment: String) {
        every { store.get(characterId) } returns characterWith()
        val ex = assertThrows<ValidationException> {
            addWeapon.execute(AddWeapon.Input(characterId, input))
        }
        assertTrue(ex.errors.any { it.contains(errorFragment, ignoreCase = true) }, "errors: ${ex.errors}")
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `appends the weapon to the character and returns its id`() {
        val existing = weaponWithId(Uuid.random(), "Dagger")
        val captured = slot<Character>()
        every { store.get(characterId) } returns characterWith(existing)
        every { store.update(characterId, capture(captured)) } returns true

        val output = addWeapon.execute(AddWeapon.Input(characterId, validWeaponInput.copy(name = "  Longsword ")))

        val weapons = captured.captured.weapons()
        assertEquals(2, weapons.size)
        assertEquals(existing, weapons[0])
        val added = weapons[1]
        assertEquals(output.weaponId, added.id)
        assertEquals("Longsword", added.name)
        assertEquals(DamageDice(1, 8), added.damageDice)
        assertEquals(DamageType.SLASHING, added.damageType)
        assertEquals(WeaponAbility.STRENGTH, added.ability)
        assertEquals(1, added.magicBonus)
        assertTrue(added.proficient)
    }

    @Test
    fun `throws CharacterNotFoundException for unknown character`() {
        every { store.get(characterId) } throws CharacterNotFoundException(characterId)

        assertThrows<CharacterNotFoundException> {
            addWeapon.execute(AddWeapon.Input(characterId, validWeaponInput))
        }
    }

    @Test
    fun `rejects blank name`() = rejects(validWeaponInput.copy(name = "  "), "name is required")

    @Test
    fun `rejects name over 50 characters`() = rejects(validWeaponInput.copy(name = "a".repeat(51)), "50 characters")

    @ParameterizedTest
    @ValueSource(ints = [0, 11])
    fun `rejects dice count outside 1 to 10`(count: Int) = rejects(validWeaponInput.copy(diceCount = count), "dice")

    @ParameterizedTest
    @ValueSource(ints = [1, 3, 7, 100])
    fun `rejects die sizes that are not standard`(size: Int) = rejects(
        validWeaponInput.copy(dieSize = size),
        "Die size"
    )

    @Test
    fun `rejects unknown damage type`() = rejects(validWeaponInput.copy(damageType = "sonic"), "Damage type")

    @Test
    fun `rejects abilities other than strength or dexterity`() =
        rejects(validWeaponInput.copy(ability = "Wisdom"), "Strength or Dexterity")

    @ParameterizedTest
    @ValueSource(ints = [-1, 4])
    fun `rejects magic bonus outside 0 to 3`(bonus: Int) = rejects(
        validWeaponInput.copy(magicBonus = bonus),
        "Magic bonus"
    )

    @Test
    fun `reports every invalid field at once`() {
        val ex = assertThrows<ValidationException> {
            addWeapon.execute(
                AddWeapon.Input(
                    characterId,
                    WeaponInput("", 0, 5, "", "", 9, false),
                )
            )
        }
        assertEquals(6, ex.errors.size)
    }

    @ParameterizedTest
    @ValueSource(ints = [4, 6, 8, 10, 12, 20])
    fun `accepts every standard die size`(size: Int) {
        every { store.get(characterId) } returns characterWith()
        every { store.update(characterId, any()) } returns true

        addWeapon.execute(
            AddWeapon.Input(characterId, validWeaponInput.copy(dieSize = size, diceCount = 10, magicBonus = 0))
        )

        verify { store.update(characterId, any()) }
    }

    @Test
    fun `throws CharacterNotFoundException when character is deleted before the update`() {
        every { store.get(characterId) } returns characterWith()
        every { store.update(characterId, any()) } returns false

        assertThrows<CharacterNotFoundException> {
            addWeapon.execute(AddWeapon.Input(characterId, validWeaponInput))
        }
    }
}
