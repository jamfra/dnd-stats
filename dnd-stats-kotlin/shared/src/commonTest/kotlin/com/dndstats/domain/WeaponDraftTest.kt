package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.uuid.Uuid

class WeaponDraftTest {

    private val id = Uuid.random()
    private val valid =
        WeaponDraft("Longsword", 1, 8, DamageType.SLASHING, WeaponAbility.STRENGTH, 1, proficient = true)

    private fun errorsOf(draft: WeaponDraft): List<WeaponError> = assertIs<Validated.Invalid<WeaponError>>(
        draft.validate(id)
    ).errors

    @Test
    fun `valid draft produces a weapon with a trimmed name`() {
        val weapon = assertIs<Validated.Valid<Weapon>>(
            valid.copy(name = "  Longsword ").validate(id)
        ).value

        assertEquals(
            Weapon(id, Name("Longsword"), Dice(1, Die.D8), DamageType.SLASHING, WeaponAbility.STRENGTH, 1, true),
            weapon
        )
    }

    @Test
    fun `rejects blank name`() = assertEquals(listOf(WeaponError.InvalidName(NameError.Required)), errorsOf(valid.copy(name = "  ")))

    @Test
    fun `rejects name over 50 characters`() = assertEquals(
        listOf(WeaponError.InvalidName(NameError.TooLong(50))),
        errorsOf(valid.copy(name = "a".repeat(51)))
    )

    @Test
    fun `rejects dice count outside 1 to 10`() {
        listOf(0, 11).forEach { count ->
            assertEquals(listOf(WeaponError.InvalidDice(DiceError.CountOutOfRange(1..10))), errorsOf(valid.copy(diceCount = count)))
        }
    }

    @Test
    fun `accepts only standard die sizes`() {
        listOf(
            4,
            6,
            8,
            10,
            12,
            20
        ).forEach { size -> assertIs<Validated.Valid<Weapon>>(valid.copy(dieSize = size).validate(id)) }
        listOf(1, 3, 7, 100).forEach { size ->
            assertEquals(
                listOf(WeaponError.InvalidDice(DiceError.UnsupportedDie(Die.entries))),
                errorsOf(valid.copy(dieSize = size))
            )
        }
    }

    @Test
    fun `requires a damage type`() = assertEquals(
        listOf(WeaponError.UnknownDamageType),
        errorsOf(valid.copy(damageType = null))
    )

    @Test
    fun `requires an ability`() =
        assertEquals(listOf(WeaponError.UnknownAbility), errorsOf(valid.copy(ability = null)))

    @Test
    fun `rejects magic bonus outside 0 to 3`() {
        listOf(-1, 4).forEach { bonus ->
            assertEquals(listOf(WeaponError.MagicBonusOutOfRange(0..3)), errorsOf(valid.copy(magicBonus = bonus)))
        }
    }

    @Test
    fun `reports every invalid field in order`() {
        assertEquals(
            listOf(
                WeaponError.InvalidName(NameError.Required),
                WeaponError.InvalidDice(DiceError.CountOutOfRange(1..10)),
                WeaponError.InvalidDice(DiceError.UnsupportedDie(Die.entries)),
                WeaponError.UnknownDamageType,
                WeaponError.UnknownAbility,
                WeaponError.MagicBonusOutOfRange(0..3),
            ),
            errorsOf(WeaponDraft("", 0, 7, null, null, 9)),
        )
    }

    @Test
    fun `weapons and dice cannot be constructed with invalid values`() {
        assertFailsWith<IllegalArgumentException> { Dice(0, Die.D8) }
        assertFailsWith<IllegalArgumentException> {
            Weapon(id, Name("Sword"), Dice(1, Die.D8), DamageType.SLASHING, WeaponAbility.STRENGTH, 4, true)
        }
    }
}
