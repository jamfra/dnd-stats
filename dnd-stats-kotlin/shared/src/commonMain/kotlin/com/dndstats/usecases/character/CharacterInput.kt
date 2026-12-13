package com.dndstats.usecases.character

import com.dndstats.domain.AbilityScore
import com.dndstats.domain.AbilityScores
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Feet
import com.dndstats.domain.Level
import com.dndstats.domain.Name
import com.dndstats.domain.ScoreName
import com.dndstats.domain.Validated
import com.dndstats.domain.mapErrors
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.toDomain

data class CharacterInput(
    val name: String,
    val species: String,
    val characterClass: ClassOption?,
    val level: Int,
    val abilityScores: AbilityScoreInput,
    val armourClassOverride: Int? = null,
    val speed: Int = CharacterDetails.DEFAULT_SPEED.value,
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
        val MAX_NAME_LENGTH: Int = Name.MAX_LENGTH
        val MAX_SPECIES_LENGTH: Int = CharacterDetails.MAX_SPECIES_LENGTH
        val LEVEL_RANGE: IntRange = Level.RANGE
        val ABILITY_SCORE_RANGE: IntRange = AbilityScore.RANGE
        val ARMOUR_CLASS_OVERRIDE_RANGE: IntRange = CharacterDetails.ARMOUR_CLASS_OVERRIDE_RANGE
        val SPEED_RANGE: IntRange = CharacterDetails.SPEED_RANGE
        const val SPEED_STEP: Int = Feet.STEP
        val DEFAULT_SPEED: Int = CharacterDetails.DEFAULT_SPEED.value
    }

    internal fun scoresByName(): Map<ScoreName, Int> = mapOf(
        ScoreName.STRENGTH to abilityScores.strength,
        ScoreName.DEXTERITY to abilityScores.dexterity,
        ScoreName.CONSTITUTION to abilityScores.constitution,
        ScoreName.INTELLIGENCE to abilityScores.intelligence,
        ScoreName.WISDOM to abilityScores.wisdom,
        ScoreName.CHARISMA to abilityScores.charisma,
    )

    internal fun toDetails(): Validated<CharacterDetails, CharacterInputError> {
        val scores = AbilityScores.validate(scoresByName())
        return CharacterDetails.validate(name, species, characterClass?.toDomain(), level, scores, armourClassOverride, speed)
            .mapErrors { it.toInputError() }
    }
}
