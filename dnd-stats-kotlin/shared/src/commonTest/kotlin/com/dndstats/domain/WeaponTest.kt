package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class WeaponTest {

    private fun weapon(name: String) = Weapon(
        id = Uuid.random(),
        name = name,
        damageDice = DamageDice(1, 8),
        damageType = DamageType.SLASHING,
        ability = WeaponAbility.STRENGTH,
        magicBonus = 0,
        proficient = true,
    )

    private val aria = Character(CharacterDetails("Aria", "Human", CharacterClass.PALADIN, 1))

    @Test
    fun `damage dice displays as count d size`() {
        assertEquals("2d6", DamageDice(2, 6).toString())
    }

    @Test
    fun `there are 13 damage types parsed case-insensitively`() {
        assertEquals(13, DamageType.entries.size)
        assertEquals(DamageType.LIGHTNING, DamageType.from("Lightning"))
        assertNull(DamageType.from("sonic"))
    }

    @Test
    fun `weapon ability is strength or dexterity`() {
        assertEquals(WeaponAbility.DEXTERITY, WeaponAbility.from("dexterity"))
        assertEquals(ScoreName.STRENGTH, WeaponAbility.STRENGTH.scoreName)
        assertNull(WeaponAbility.from("wisdom"))
    }

    @Test
    fun `character has no weapons by default`() {
        assertTrue(aria.weapons().isEmpty())
    }

    @Test
    fun `addWeapon appends without changing the original`() {
        val sword = weapon("Sword")
        val bow = weapon("Bow")

        val armed = aria.addWeapon(sword).addWeapon(bow)

        assertEquals(listOf(sword, bow), armed.weapons())
        assertTrue(aria.weapons().isEmpty())
    }

    @Test
    fun `replaceWeapon swaps the weapon with the same id in place`() {
        val sword = weapon("Sword")
        val bow = weapon("Bow")
        val renamed = sword.copy(name = "Flame Tongue", magicBonus = 2)

        val armed = aria.addWeapon(sword).addWeapon(bow).replaceWeapon(renamed)

        assertEquals(listOf(renamed, bow), armed.weapons())
    }

    @Test
    fun `removeWeapon removes only that weapon`() {
        val sword = weapon("Sword")
        val bow = weapon("Bow")

        val armed = aria.addWeapon(sword).addWeapon(bow).removeWeapon(sword.id)

        assertEquals(listOf(bow), armed.weapons())
        assertFalse(armed.hasWeapon(sword.id))
        assertTrue(armed.hasWeapon(bow.id))
    }

    @Test
    fun `withDetails keeps weapons`() {
        val sword = weapon("Sword")

        val edited = aria.addWeapon(
            sword
        ).withDetails(CharacterDetails("Aria", "Elf", CharacterClass.BARD, 4, AbilityScores.default(), 14))

        assertEquals(listOf(sword), edited.weapons())
        assertEquals(CharacterClass.BARD, edited.details().characterClass)
        assertEquals(14, edited.armourClass())
    }
}
