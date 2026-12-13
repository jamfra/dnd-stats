package com.dndstats.domain

enum class ScoreName { STRENGTH, DEXTERITY, CONSTITUTION, INTELLIGENCE, WISDOM, CHARISMA }

data class AbilityScores(
    val strength: AbilityScore,
    val dexterity: AbilityScore,
    val constitution: AbilityScore,
    val intelligence: AbilityScore,
    val wisdom: AbilityScore,
    val charisma: AbilityScore,
) {
    companion object {
        private val DEFAULT = AbilityScores(
            strength = AbilityScore(15),
            dexterity = AbilityScore(13),
            constitution = AbilityScore(14),
            intelligence = AbilityScore(10),
            wisdom = AbilityScore(12),
            charisma = AbilityScore(8),
        )

        fun default() = DEFAULT

        fun validate(scores: Map<ScoreName, Int>): Validated<AbilityScores, CharacterError> {
            val parsed = ScoreName.entries.associateWith { name -> scores[name]?.let(AbilityScore::parse) }
            val errors = parsed.filterValues {
                it == null
            }.keys.map { CharacterError.AbilityScoreOutOfRange(it, AbilityScore.RANGE) }
            if (errors.isNotEmpty()) return Validated.Invalid(errors)
            fun score(name: ScoreName) = checkNotNull(parsed[name])
            return Validated.Valid(
                AbilityScores(
                    strength = score(ScoreName.STRENGTH),
                    dexterity = score(ScoreName.DEXTERITY),
                    constitution = score(ScoreName.CONSTITUTION),
                    intelligence = score(ScoreName.INTELLIGENCE),
                    wisdom = score(ScoreName.WISDOM),
                    charisma = score(ScoreName.CHARISMA),
                ),
            )
        }
    }

    fun get(name: ScoreName): AbilityScore = when (name) {
        ScoreName.STRENGTH -> strength
        ScoreName.DEXTERITY -> dexterity
        ScoreName.CONSTITUTION -> constitution
        ScoreName.INTELLIGENCE -> intelligence
        ScoreName.WISDOM -> wisdom
        ScoreName.CHARISMA -> charisma
    }

    fun addScores(other: AbilityScores) = AbilityScores(
        strength = strength + other.strength,
        dexterity = dexterity + other.dexterity,
        constitution = constitution + other.constitution,
        intelligence = intelligence + other.intelligence,
        wisdom = wisdom + other.wisdom,
        charisma = charisma + other.charisma,
    )
}
