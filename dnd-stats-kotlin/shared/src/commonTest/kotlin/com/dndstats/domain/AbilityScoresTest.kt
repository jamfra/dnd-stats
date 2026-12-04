package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class AbilityScoresTest {

    @Test
    fun `adds scores together`() {
        val scores = AbilityScores(10, 10, 10, 10, 10, 10)
        val result = scores.addScores(AbilityScores(1, 2, 3, 4, 5, 6))
        assertEquals(AbilityScores(11, 12, 13, 14, 15, 16), result)
    }

    @Test
    fun `caps scores at 30`() {
        val scores = AbilityScores(30, 30, 30, 30, 30, 30)
        val result = scores.addScores(AbilityScores(1, 1, 1, 1, 1, 1))
        assertEquals(AbilityScores(30, 30, 30, 30, 30, 30), result)
    }

    @Test
    fun `returns value and modifier`() {
        val scores = AbilityScores.default()
        assertEquals(ScoreResult(score = 15, modifier = 2), scores.get(ScoreName.STRENGTH))
    }

    @Test
    fun `rounds down for odd scores below 10`() {
        val scores = AbilityScores(9, 8, 1, 10, 11, 30)
        assertEquals(ScoreResult(score = 9, modifier = -1), scores.get(ScoreName.STRENGTH))
        assertEquals(ScoreResult(score = 8, modifier = -1), scores.get(ScoreName.DEXTERITY))
        assertEquals(ScoreResult(score = 1, modifier = -5), scores.get(ScoreName.CONSTITUTION))
        assertEquals(ScoreResult(score = 10, modifier = 0), scores.get(ScoreName.INTELLIGENCE))
        assertEquals(ScoreResult(score = 11, modifier = 0), scores.get(ScoreName.WISDOM))
        assertEquals(ScoreResult(score = 30, modifier = 10), scores.get(ScoreName.CHARISMA))
    }

    @Test
    fun `validate accepts scores between 1 and 30`() {
        val scores = ScoreName.entries.associateWith { 30 }

        assertEquals(
            AbilityScores(30, 30, 30, 30, 30, 30),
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
        assertFailsWith<IllegalArgumentException> { AbilityScores(0, 10, 10, 10, 10, 10) }
        assertFailsWith<IllegalArgumentException> { AbilityScores(10, 10, 10, 10, 10, 31) }
    }
}
