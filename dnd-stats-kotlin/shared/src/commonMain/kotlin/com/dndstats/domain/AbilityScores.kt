package com.dndstats.domain

enum class ScoreName(val displayName: String) {
    STRENGTH("Strength"),
    DEXTERITY("Dexterity"),
    CONSTITUTION("Constitution"),
    INTELLIGENCE("Intelligence"),
    WISDOM("Wisdom"),
    CHARISMA("Charisma"),
}

data class ScoreResult(val score: Int, val modifier: Int)

data class AbilityScores(
    val strength: Int,
    val dexterity: Int,
    val constitution: Int,
    val intelligence: Int,
    val wisdom: Int,
    val charisma: Int,
) {
    init {
        val errors = errorsFor(ScoreName.entries.associateWith { scoreFor(it) })
        require(errors.isEmpty()) { "Invalid ability scores: $errors" }
    }

    companion object {
        private const val BASE_SCORE = 10
        val SCORE_RANGE = 1..30

        fun default() = AbilityScores(
            strength = 15,
            dexterity = 13,
            constitution = 14,
            intelligence = 10,
            wisdom = 12,
            charisma = 8,
        )

        fun validate(scores: Map<ScoreName, Int>): Validated<AbilityScores, CharacterError> {
            val errors = errorsFor(scores)
            if (errors.isNotEmpty()) return Validated.Invalid(errors)
            return Validated.Valid(
                AbilityScores(
                    strength = scores.getValue(ScoreName.STRENGTH),
                    dexterity = scores.getValue(ScoreName.DEXTERITY),
                    constitution = scores.getValue(ScoreName.CONSTITUTION),
                    intelligence = scores.getValue(ScoreName.INTELLIGENCE),
                    wisdom = scores.getValue(ScoreName.WISDOM),
                    charisma = scores.getValue(ScoreName.CHARISMA),
                ),
            )
        }

        private fun errorsFor(scores: Map<ScoreName, Int>): List<CharacterError> = ScoreName.entries.mapNotNull { name ->
            val score = scores[name]
            if (score != null && score in SCORE_RANGE) null else CharacterError.AbilityScoreOutOfRange(name, SCORE_RANGE)
        }

        private fun modifier(score: Int): Int = (score - BASE_SCORE).floorDiv(2)

        private fun cap(score: Int): Int = minOf(score, SCORE_RANGE.last)
    }

    fun get(name: ScoreName): ScoreResult {
        val score = scoreFor(name)
        return ScoreResult(score = score, modifier = modifier(score))
    }

    fun addScores(other: AbilityScores) = AbilityScores(
        strength = cap(strength + other.strength),
        dexterity = cap(dexterity + other.dexterity),
        constitution = cap(constitution + other.constitution),
        intelligence = cap(intelligence + other.intelligence),
        wisdom = cap(wisdom + other.wisdom),
        charisma = cap(charisma + other.charisma),
    )

    private fun scoreFor(name: ScoreName) = when (name) {
        ScoreName.STRENGTH -> strength
        ScoreName.DEXTERITY -> dexterity
        ScoreName.CONSTITUTION -> constitution
        ScoreName.INTELLIGENCE -> intelligence
        ScoreName.WISDOM -> wisdom
        ScoreName.CHARISMA -> charisma
    }
}
