package com.dndstats.usecases

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class PreviewAttackTest {

    private val store = mockk<CharacterStore>()
    private val previewAttack = PreviewAttack(store)
    private val characterId = Uuid.random()

    @Test
    fun `previews attack and damage for the character without saving`() {
        every { store.get(characterId) } returns characterWith()

        val output = previewAttack.execute(PreviewAttack.Input(characterId, validWeaponInput))

        assertEquals(PreviewAttack.Output.Preview(attackBonus = 5, damageDice = "1d8", damageBonus = 3, damageType = "slashing"), output)
        verify(exactly = 0) { store.update(any(), any()) }
        verify(exactly = 0) { store.save(any()) }
    }

    @Test
    fun `uses dexterity and leaves out proficiency when the weapon asks for it`() {
        every { store.get(characterId) } returns characterWith()
        val dagger = validWeaponInput.copy(
            name = "Dagger",
            dieSize = 4,
            damageType = "piercing",
            ability = "Dexterity",
            magicBonus = 0,
            proficient = false,
        )

        val output = previewAttack.execute(PreviewAttack.Input(characterId, dagger))

        assertEquals(PreviewAttack.Output.Preview(attackBonus = 1, damageDice = "1d4", damageBonus = 1, damageType = "piercing"), output)
    }

    @Test
    fun `reports invalid input without touching the store`() {
        val output = previewAttack.execute(PreviewAttack.Input(characterId, validWeaponInput.copy(name = "", magicBonus = 9)))

        assertEquals(
            PreviewAttack.Output.Invalid(listOf(WeaponInputError.NameRequired, WeaponInputError.MagicBonusOutOfRange(0..3))),
            output,
        )
        verify(exactly = 0) { store.get(any()) }
    }

    @Test
    fun `reports a character that does not exist`() {
        every { store.get(characterId) } returns null

        assertEquals(PreviewAttack.Output.CharacterNotFound, previewAttack.execute(PreviewAttack.Input(characterId, validWeaponInput)))
    }
}
