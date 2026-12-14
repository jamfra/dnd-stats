package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class EquippedWeaponTest {

    private val scores =
        AbilityScores(AbilityScore(15), AbilityScore(8), AbilityScore(13), AbilityScore(10), AbilityScore(12), AbilityScore(14))
    private val aria =
        Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(1), scores))

    private fun weapon(
        name: String = "Longsword",
        ability: WeaponAbility = WeaponAbility.STRENGTH,
        magicBonus: Int = 0,
        proficient: Boolean = true,
    ) = Weapon(Uuid.random(), Name(name), Dice(1, Die.D8), DamageType.SLASHING, ability, magicBonus, proficient)

    @Test
    fun `nothing is equipped by default`() {
        assertNull(aria.addWeapon(weapon()).equippedWeapon())
    }

    @Test
    fun `equips one of its weapons`() {
        val sword = weapon()

        assertEquals(sword, aria.addWeapon(sword).equip(sword.id).equipped().equippedWeapon())
    }

    @Test
    fun `equipping another weapon replaces the equipped one`() {
        val sword = weapon("Sword")
        val bow = weapon("Bow")

        val character = aria.addWeapon(sword).addWeapon(bow).equip(sword.id).equipped().equip(bow.id).equipped()

        assertEquals(bow, character.equippedWeapon())
    }

    @Test
    fun `unequips the equipped weapon`() {
        val sword = weapon()

        assertNull(aria.addWeapon(sword).equip(sword.id).equipped().unequip().equippedWeapon())
    }

    @Test
    fun `equipping is neither a build change nor play`() {
        val sword = weapon()
        val armed = aria.addWeapon(sword)

        val equipped = armed.equip(sword.id).equipped()

        assertEquals(armed.buildVersion, equipped.buildVersion)
        assertEquals(armed.playState, equipped.playState)
        assertEquals(armed.buildVersion, equipped.unequip().buildVersion)
    }

    @Test
    fun `cannot equip a weapon it does not carry`() {
        assertEquals(Equip.NotCarried, aria.equip(Uuid.random()))
    }

    @Test
    fun `cannot be built with an equipped weapon it does not carry`() {
        assertFailsWith<IllegalArgumentException> { Character(aria.details, equippedWeaponId = Uuid.random()) }
    }

    @Test
    fun `removing the equipped weapon unequips it`() {
        val sword = weapon()

        assertNull(aria.addWeapon(sword).equip(sword.id).equipped().removeWeapon(sword.id).equippedWeapon())
    }

    @Test
    fun `removing another weapon keeps the equipped one`() {
        val sword = weapon("Sword")
        val bow = weapon("Bow")

        val character = aria.addWeapon(sword).addWeapon(bow).equip(sword.id).equipped().removeWeapon(bow.id)

        assertEquals(sword, character.equippedWeapon())
    }

    @Test
    fun `editing the equipped weapon keeps it equipped with the new stats`() {
        val sword = weapon()
        val reforged = sword.copy(magicBonus = 2)

        val character = aria.addWeapon(sword).equip(sword.id).equipped().replaceWeapon(reforged)

        assertEquals(reforged, character.equippedWeapon())
    }

    @Test
    fun `attack bonus adds ability modifier, proficiency bonus and magic bonus`() {
        assertEquals(5, aria.attackWith(weapon(magicBonus = 1)).attackBonus)
    }

    @Test
    fun `attack bonus leaves out proficiency bonus for a weapon without proficiency`() {
        assertEquals(3, aria.attackWith(weapon(magicBonus = 1, proficient = false)).attackBonus)
    }

    @Test
    fun `attack bonus uses the weapon's ability`() {
        assertEquals(1, aria.attackWith(weapon(ability = WeaponAbility.DEXTERITY)).attackBonus)
    }

    @Test
    fun `attack bonus follows proficiency bonus as level rises`() {
        val levelFive = Character(aria.details.copy(level = Level(5)))

        assertEquals(6, levelFive.attackWith(weapon(magicBonus = 1)).attackBonus)
    }

    @Test
    fun `damage bonus adds ability modifier and magic bonus but not proficiency`() {
        assertEquals(3, aria.attackWith(weapon(magicBonus = 1)).damageBonus)
    }

    @Test
    fun `damage bonus can be negative`() {
        assertEquals(-1, aria.attackWith(weapon(ability = WeaponAbility.DEXTERITY)).damageBonus)
    }
}
