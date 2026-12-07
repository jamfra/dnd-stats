package com.dndstats.usecases

import com.dndstats.domain.AbilityScores
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Validated
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CharacterInputTest {

    @Test
    fun `maps each ability score to the matching score`() {
        val input = validCharacterInput.copy(
            characterClass = "wizard",
            armourClassOverride = 17,
            speed = 25,
            abilityScores = CharacterInput.AbilityScoreInput(1, 2, 3, 4, 5, 6),
        )

        assertEquals(
            Validated.Valid(
                CharacterDetails("Aria", "Human", CharacterClass.WIZARD, 1, AbilityScores(1, 2, 3, 4, 5, 6), 17, 25)
            ),
            input.toDetails(),
        )
    }

    @Test
    fun `maps every domain error to a port error`() {
        val input = CharacterInput(
            name = "",
            species = "a".repeat(51),
            characterClass = "Pirate",
            level = 25,
            abilityScores = CharacterInput.AbilityScoreInput(0, 10, 10, 10, 10, 35),
            armourClassOverride = 31,
            speed = 7,
        )

        assertEquals(
            Validated.Invalid(
                listOf(
                    CharacterInputError.NameRequired,
                    CharacterInputError.SpeciesTooLong(50),
                    CharacterInputError.UnknownClass,
                    CharacterInputError.LevelOutOfRange(1..20),
                    CharacterInputError.AbilityScoreOutOfRange("strength", 1..30),
                    CharacterInputError.AbilityScoreOutOfRange("charisma", 1..30),
                    CharacterInputError.ArmourClassOverrideOutOfRange(1..30),
                    CharacterInputError.SpeedInvalid(0..120, 5),
                ),
            ),
            input.toDetails(),
        )
    }

    @Test
    fun `lists the twelve classes by display name`() {
        assertEquals(CharacterClass.entries.map { it.displayName }, CharacterInput.AVAILABLE_CLASSES)
        assertEquals(12, CharacterInput.AVAILABLE_CLASSES.size)
    }
}
