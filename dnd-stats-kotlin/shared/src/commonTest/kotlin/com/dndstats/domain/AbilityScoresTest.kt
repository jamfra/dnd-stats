package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class AbilityScoresTest {

    @Test
    fun `adds scores together`() {
        val scores = AbilityScores(
            AbilityScore(10),
            AbilityScore(10),
            AbilityScore(10),
            AbilityScore(10),
            AbilityScore(10),
            AbilityScore(10)
        )
        val result = scores.addScores(
            AbilityScores(AbilityScore(1), AbilityScore(2), AbilityScore(3), AbilityScore(4), AbilityScore(5), AbilityScore(6))
        )
        assertEquals(
            AbilityScores(AbilityScore(11), AbilityScore(12), AbilityScore(13), AbilityScore(14), AbilityScore(15), AbilityScore(16)),
            result
        )
    }

    @Test
    fun `caps scores at 30`() {
        val scores = AbilityScores(
            AbilityScore(30),
            AbilityScore(30),
            AbilityScore(30),
            AbilityScore(30),
            AbilityScore(30),
            AbilityScore(30)
        )
        val result = scores.addScores(
            AbilityScores(AbilityScore(1), AbilityScore(1), AbilityScore(1), AbilityScore(1), AbilityScore(1), AbilityScore(1))
        )
        assertEquals(
            AbilityScores(AbilityScore(30), AbilityScore(30), AbilityScore(30), AbilityScore(30), AbilityScore(30), AbilityScore(30)),
            result
        )
    }

    @Test
    fun `returns value and modifier`() {
        val scores = AbilityScores.default()
        assertEquals(AbilityScore(15), scores.get(ScoreName.STRENGTH))
        assertEquals(2, scores.get(ScoreName.STRENGTH).modifier)
    }

    @Test
    fun `rounds down for odd scores below 10`() {
        val scores =
            AbilityScores(AbilityScore(9), AbilityScore(8), AbilityScore(1), AbilityScore(10), AbilityScore(11), AbilityScore(30))
        assertEquals(-1, scores.get(ScoreName.STRENGTH).modifier)
        assertEquals(-1, scores.get(ScoreName.DEXTERITY).modifier)
        assertEquals(-5, scores.get(ScoreName.CONSTITUTION).modifier)
        assertEquals(0, scores.get(ScoreName.INTELLIGENCE).modifier)
        assertEquals(0, scores.get(ScoreName.WISDOM).modifier)
        assertEquals(10, scores.get(ScoreName.CHARISMA).modifier)
    }

    @Test
    fun `validate accepts scores between 1 and 30`() {
        val scores = ScoreName.entries.associateWith { 30 }

        assertEquals(
            AbilityScores(AbilityScore(30), AbilityScore(30), AbilityScore(30), AbilityScore(30), AbilityScore(30), AbilityScore(30)),
            assertIs<Validated.Valid<AbilityScores>>(AbilityScores.validate(scores)).value
        )
    }

    @Test
    fun `validate reports each out of range score in order`() {
        val scores = mapOf(
            ScoreName.STRENGTH to 0,
            ScoreName.DEXTERITY to 10,
            ScoreName.CONSTITUTION to 10,
            ScoreName.INTELLIGENCE to 31,
            ScoreName.WISDOM to 10,
            ScoreName.CHARISMA to 10,
        )

        assertEquals(
            listOf(
                CharacterError.AbilityScoreOutOfRange(ScoreName.STRENGTH, 1..30),
                CharacterError.AbilityScoreOutOfRange(ScoreName.INTELLIGENCE, 1..30),
            ),
            assertIs<Validated.Invalid<CharacterError>>(AbilityScores.validate(scores)).errors,
        )
    }

    @Test
    fun `cannot be constructed with out of range scores`() {
        assertFailsWith<IllegalArgumentException> {
            AbilityScores(
                AbilityScore(0),
                AbilityScore(10),
                AbilityScore(10),
                AbilityScore(10),
                AbilityScore(10),
                AbilityScore(10)
            )
        }
        assertFailsWith<IllegalArgumentException> {
            AbilityScores(
                AbilityScore(10),
                AbilityScore(10),
                AbilityScore(10),
                AbilityScore(10),
                AbilityScore(10),
                AbilityScore(31)
            )
        }
    }
}
