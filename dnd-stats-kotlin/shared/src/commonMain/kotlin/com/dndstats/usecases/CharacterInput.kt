package com.dndstats.usecases

import com.dndstats.domain.AbilityScores
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.ScoreName
import com.dndstats.domain.Validated
import com.dndstats.domain.mapErrors

data class CharacterInput(
    val name: String,
    val species: String,
    val characterClass: String,
    val level: Int,
    val abilityScores: AbilityScoreInput,
    val armourClassOverride: Int? = null,
) {
    data class AbilityScoreInput(
        val strength: Int,
        val dexterity: Int,
        val constitution: Int,
        val intelligence: Int,
        val wisdom: Int,
        val charisma: Int,
    )

    companion object {
        val AVAILABLE_CLASSES: List<String> = CharacterClass.entries.map { it.displayName }
        val MAX_NAME_LENGTH: Int = CharacterDetails.MAX_NAME_LENGTH
        val MAX_SPECIES_LENGTH: Int = CharacterDetails.MAX_SPECIES_LENGTH
        val LEVEL_RANGE: IntRange = CharacterDetails.LEVEL_RANGE
        val ABILITY_SCORE_RANGE: IntRange = AbilityScores.SCORE_RANGE
        val ARMOUR_CLASS_OVERRIDE_RANGE: IntRange = CharacterDetails.ARMOUR_CLASS_OVERRIDE_RANGE
    }

    internal fun toDetails(): Validated<CharacterDetails, CharacterInputError> {
        val scores = AbilityScores.validate(
            mapOf(
                ScoreName.STRENGTH to abilityScores.strength,
                ScoreName.DEXTERITY to abilityScores.dexterity,
                ScoreName.CONSTITUTION to abilityScores.constitution,
                ScoreName.INTELLIGENCE to abilityScores.intelligence,
                ScoreName.WISDOM to abilityScores.wisdom,
                ScoreName.CHARISMA to abilityScores.charisma,
            ),
        )
        return CharacterDetails.validate(name, species, characterClass, level, scores, armourClassOverride)
            .mapErrors { it.toInputError() }
    }
}
