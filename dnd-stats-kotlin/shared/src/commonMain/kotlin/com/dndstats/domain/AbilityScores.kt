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

        fun validate(scores: Map<ScoreName, Int>): Validated<AbilityScores, CharacterError> = validate {
            val parsed = ScoreName.entries.associateWith { name ->
                required(scores[name]?.let(AbilityScore::parse), CharacterError.AbilityScoreOutOfRange(name, AbilityScore.RANGE))
            }
            fun score(name: ScoreName) = parsed.getValue(name)()
            build {
                AbilityScores(
                    strength = score(ScoreName.STRENGTH),
                    dexterity = score(ScoreName.DEXTERITY),
                    constitution = score(ScoreName.CONSTITUTION),
                    intelligence = score(ScoreName.INTELLIGENCE),
                    wisdom = score(ScoreName.WISDOM),
                    charisma = score(ScoreName.CHARISMA),
                )
            }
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
}
