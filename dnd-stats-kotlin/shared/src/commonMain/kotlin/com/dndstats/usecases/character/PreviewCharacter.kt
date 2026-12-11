package com.dndstats.usecases.character

import com.dndstats.domain.AbilityScores
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.CharacterRules
import com.dndstats.domain.Validated
import com.dndstats.usecases.AbilityOption
import com.dndstats.usecases.toDomain
import com.dndstats.usecases.toOption

class PreviewCharacter {
    data class Input(val character: CharacterInput)

    data class Output(
        val modifiers: Map<String, Int>,
        val calculatedArmourClass: Int?,
        val armourClass: Int?,
        val hitpoints: Int?,
        val proficiencyBonus: Int?,
        val hitDie: Int?,
        val savingThrowProficiencies: List<AbilityOption>,
        val errors: List<CharacterInputError>,
    )

    fun execute(input: Input): Output {
        val character = input.character
        val modifiers = character.scoresByName()
            .filterValues { it in AbilityScores.SCORE_RANGE }
            .entries.associate { (name, score) -> name.name.lowercase() to CharacterRules.modifier(score) }
        val characterClass = character.characterClass?.toDomain()
        val level = character.level.takeIf { it in CharacterDetails.LEVEL_RANGE }
        val calculatedArmourClass = modifiers["dexterity"]?.let(CharacterRules::armourClass)
        val validOverride = character.armourClassOverride?.takeIf { it in CharacterDetails.ARMOUR_CLASS_OVERRIDE_RANGE }
        val constitution = modifiers["constitution"]

        return Output(
            modifiers = modifiers,
            calculatedArmourClass = calculatedArmourClass,
            armourClass = validOverride ?: calculatedArmourClass,
            hitpoints = if (characterClass != null && level != null && constitution != null) {
                CharacterRules.hitPoints(characterClass.hitDie, level, constitution)
            } else {
                null
            },
            proficiencyBonus = level?.let(CharacterRules::proficiencyBonus),
            hitDie = characterClass?.hitDie,
            savingThrowProficiencies = characterClass?.savingThrows?.map { it.toOption() }.orEmpty(),
            errors = (character.toDetails() as? Validated.Invalid)?.errors.orEmpty(),
        )
    }
}
