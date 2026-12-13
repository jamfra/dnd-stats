package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class CharacterDetailsTest {

    private val validScores: Validated<AbilityScores, CharacterError> = Validated.Valid(AbilityScores.default())

    private fun validate(
        name: String = "Aria",
        species: String = "Elf",
        characterClass: CharacterClass? = CharacterClass.PALADIN,
        level: Int = 1,
        abilityScores: Validated<AbilityScores, CharacterError> = validScores,
        armourClassOverride: Int? = null,
        speed: Int = 30,
    ) = CharacterDetails.validate(name, species, characterClass, level, abilityScores, armourClassOverride, speed)

    private fun errorsOf(result: Validated<CharacterDetails, CharacterError>): List<CharacterError> =
        assertIs<Validated.Invalid<CharacterError>>(result).errors

    @Test
    fun `valid input produces trimmed details`() {
        val result = validate(name = "  Aria ", species = " Elf ", armourClassOverride = 16)

        assertEquals(
            CharacterDetails("Aria", "Elf", CharacterClass.PALADIN, 1, AbilityScores.default(), 16),
            assertIs<Validated.Valid<CharacterDetails>>(result).value,
        )
    }

    @Test
    fun `rejects blank name`() = assertEquals(listOf(CharacterError.NameRequired), errorsOf(validate(name = "   ")))

    @Test
    fun `rejects name over 50 characters`() =
        assertEquals(listOf(CharacterError.NameTooLong(50)), errorsOf(validate(name = "a".repeat(51))))

    @Test
    fun `rejects species over 50 characters`() =
        assertEquals(listOf(CharacterError.SpeciesTooLong(50)), errorsOf(validate(species = "a".repeat(51))))

    @Test
    fun `requires a class`() = assertEquals(
        listOf(CharacterError.UnknownClass),
        errorsOf(validate(characterClass = null))
    )

    @Test
    fun `rejects level outside 1 to 20`() {
        assertEquals(listOf(CharacterError.LevelOutOfRange(1..20)), errorsOf(validate(level = 0)))
        assertEquals(listOf(CharacterError.LevelOutOfRange(1..20)), errorsOf(validate(level = 21)))
    }

    @Test
    fun `rejects armour class override outside 1 to 30`() {
        assertEquals(
            listOf(CharacterError.ArmourClassOverrideOutOfRange(1..30)),
            errorsOf(validate(armourClassOverride = 0))
        )
        assertEquals(
            listOf(CharacterError.ArmourClassOverrideOutOfRange(1..30)),
            errorsOf(validate(armourClassOverride = 31))
        )
    }

    @Test
    fun `reports every error in field order including ability score errors`() {
        val scoreError = CharacterError.AbilityScoreOutOfRange(ScoreName.STRENGTH, 1..30)

        val result = validate(
            name = "",
            species = "a".repeat(51),
            characterClass = null,
            level = 25,
            abilityScores = Validated.Invalid(listOf(scoreError)),
            armourClassOverride = 35,
        )

        assertEquals(
            listOf(
                CharacterError.NameRequired,
                CharacterError.SpeciesTooLong(50),
                CharacterError.UnknownClass,
                CharacterError.LevelOutOfRange(1..20),
                scoreError,
                CharacterError.ArmourClassOverrideOutOfRange(1..30),
            ),
            errorsOf(result),
        )
    }

    @Test
    fun `cannot be constructed with invalid values`() {
        assertFailsWith<IllegalArgumentException> { CharacterDetails("", "Elf", CharacterClass.PALADIN, 1) }
        assertFailsWith<IllegalArgumentException> { CharacterDetails("Aria ", "Elf", CharacterClass.PALADIN, 1) }
        assertFailsWith<IllegalArgumentException> { CharacterDetails("Aria", "Elf", CharacterClass.PALADIN, 0) }
        assertFailsWith<IllegalArgumentException> {
            CharacterDetails("Aria", "Elf", CharacterClass.PALADIN, 1, armourClassOverride = 31)
        }
    }

    @Test
    fun `speed defaults to 30 feet`() = assertEquals(30, CharacterDetails("Aria", "Elf", CharacterClass.PALADIN, 1).speed)

    @Test
    fun `speed is a multiple of 5 between 0 and 120`() {
        assertEquals(0, assertIs<Validated.Valid<CharacterDetails>>(validate(speed = 0)).value.speed)
        assertEquals(120, assertIs<Validated.Valid<CharacterDetails>>(validate(speed = 120)).value.speed)
        assertEquals(listOf(CharacterError.SpeedInvalid(0..120, 5)), errorsOf(validate(speed = 33)))
        assertEquals(listOf(CharacterError.SpeedInvalid(0..120, 5)), errorsOf(validate(speed = 125)))
        assertEquals(listOf(CharacterError.SpeedInvalid(0..120, 5)), errorsOf(validate(speed = -5)))
        assertFailsWith<IllegalArgumentException> { CharacterDetails("Aria", "Elf", CharacterClass.PALADIN, 1, speed = 31) }
    }
}
