package com.dndstats.usecases.weapons

import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.WeaponAbilityOption
import com.dndstats.usecases.characterWith
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.validWeaponInput
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class PreviewAttackTest {

    private val store = mockStore()
    private val previewAttack = PreviewAttack(store)
    private val characterId = Uuid.random()

    @Test
    fun `previews attack and damage for the character without saving`() {
        every { store.get(characterId) } returns characterWith()

        val output = previewAttack.execute(PreviewAttack.Input(characterId, validWeaponInput))

        assertEquals(
            PreviewAttack.Output.Preview(attackBonus = 5, damageDice = "1d8", damageBonus = 3, damageType = DamageTypeOption.SLASHING),
            output
        )
        verify(exactly = 0) { store.update(any(), any()) }
        verify(exactly = 0) { store.save(any()) }
    }

    @Test
    fun `uses dexterity and leaves out proficiency when the weapon asks for it`() {
        every { store.get(characterId) } returns characterWith()
        val dagger = validWeaponInput.copy(
            name = "Dagger",
            dieSize = 4,
            damageType = DamageTypeOption.PIERCING,
            ability = WeaponAbilityOption.DEXTERITY,
            magicBonus = 0,
            proficient = false,
        )

        val output = previewAttack.execute(PreviewAttack.Input(characterId, dagger))

        assertEquals(
            PreviewAttack.Output.Preview(attackBonus = 1, damageDice = "1d4", damageBonus = 1, damageType = DamageTypeOption.PIERCING),
            output
        )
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
