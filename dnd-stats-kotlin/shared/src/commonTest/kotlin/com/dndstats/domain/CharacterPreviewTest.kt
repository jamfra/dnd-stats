package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class CharacterPreviewTest {

    private val scores = mapOf(
        ScoreName.STRENGTH to 16,
        ScoreName.DEXTERITY to 12,
        ScoreName.CONSTITUTION to 14,
        ScoreName.INTELLIGENCE to 8,
        ScoreName.WISDOM to 10,
        ScoreName.CHARISMA to 9,
    )

    private fun preview(
        scores: Map<ScoreName, Int> = this.scores,
        characterClass: CharacterClass? = CharacterClass.FIGHTER,
        level: Int = 5,
        armourClassOverride: Int? = null,
    ) = CharacterPreview.of(scores, characterClass, level, armourClassOverride)

    @Test
    fun `matches the stats of the equivalent character`() {
        val details = CharacterDetails(
            Name("Brakka"),
            Species("Dwarf"),
            CharacterClass.FIGHTER,
            Level(5),
            assertIs<Validated.Valid<AbilityScores>>(AbilityScores.validate(scores)).value,
            armourClassOverride = 17,
        )
        val character = Character(details)

        val result = preview(armourClassOverride = 17)

        assertEquals(character.armourClass(), result.armourClass)
        assertEquals(character.maxHitPoints(), result.maxHitPoints)
        assertEquals(character.proficiencyBonus(), result.proficiencyBonus)
        assertEquals(ScoreName.entries.associateWith { character.getStat(it).modifier }, result.modifiers)
    }

    @Test
    fun `uses a valid override even when dexterity is out of range`() {
        val result = preview(scores + (ScoreName.DEXTERITY to 0), armourClassOverride = 15)

        assertNull(result.calculatedArmourClass)
        assertEquals(15, result.armourClass)
        assertNull(result.modifiers[ScoreName.DEXTERITY])
    }

    @Test
    fun `ignores an out of range override`() {
        assertEquals(11, preview(armourClassOverride = 40).armourClass)
    }

    @Test
    fun `leaves class and level dependent values empty when they are invalid`() {
        val noClass = preview(characterClass = null)
        assertNull(noClass.maxHitPoints)
        assertNull(noClass.hitDie)
        assertEquals(emptyList(), noClass.savingThrows)

        val badLevel = preview(level = 0)
        assertNull(badLevel.maxHitPoints)
        assertNull(badLevel.proficiencyBonus)
        assertEquals(Die.D10, badLevel.hitDie)
    }
}
