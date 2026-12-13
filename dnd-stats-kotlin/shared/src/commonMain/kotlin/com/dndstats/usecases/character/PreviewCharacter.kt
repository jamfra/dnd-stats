package com.dndstats.usecases.character

import com.dndstats.domain.CharacterPreview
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
        val preview = CharacterPreview.of(
            scores = character.scoresByName(),
            characterClass = character.characterClass?.toDomain(),
            level = character.level,
            armourClassOverride = character.armourClassOverride,
        )
        return Output(
            modifiers = preview.modifiers.mapKeys { (name, _) -> name.name.lowercase() },
            calculatedArmourClass = preview.calculatedArmourClass,
            armourClass = preview.armourClass,
            hitpoints = preview.maxHitPoints?.value,
            proficiencyBonus = preview.proficiencyBonus,
            hitDie = preview.hitDie?.sides,
            savingThrowProficiencies = preview.savingThrows.map { it.toOption() },
            errors = (character.toDetails() as? Validated.Invalid)?.errors.orEmpty(),
        )
    }
}
