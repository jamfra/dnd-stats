package com.dndstats.usecases.character

import com.dndstats.domain.AbilityScore
import com.dndstats.domain.AbilityScores
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Feet
import com.dndstats.domain.Level
import com.dndstats.domain.Name
import com.dndstats.domain.Species
import com.dndstats.domain.Validated
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.validCharacterInput
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CharacterInputTest {

    @Test
    fun `maps each ability score to the matching score`() {
        val input = validCharacterInput.copy(
            characterClass = ClassOption.WIZARD,
            armourClassOverride = 17,
            speed = 25,
            abilityScores = CharacterInput.AbilityScoreInput(1, 2, 3, 4, 5, 6),
        )

        assertEquals(
            Validated.Valid(
                CharacterDetails(
                    Name("Aria"),
                    Species("Human"),
                    CharacterClass.WIZARD,
                    Level(1),
                    AbilityScores(AbilityScore(1), AbilityScore(2), AbilityScore(3), AbilityScore(4), AbilityScore(5), AbilityScore(6)),
                    17,
                    Feet(25)
                )
            ),
            input.toDetails(),
        )
    }

    @Test
    fun `maps every domain error to a port error`() {
        val input = CharacterInput(
            name = "",
            species = "a".repeat(51),
            characterClass = null,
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
}
