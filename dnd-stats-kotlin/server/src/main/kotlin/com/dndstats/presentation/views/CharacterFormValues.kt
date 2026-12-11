package com.dndstats.presentation.views

import com.dndstats.presentation.classOption
import com.dndstats.presentation.label
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.sheet.CharacterSheet
import io.ktor.http.*

data class CharacterFormValues(
    val name: String = "",
    val species: String = "",
    val characterClass: String = "",
    val level: String = "1",
    val abilityScores: Map<String, String> = ABILITY_SCORES.keys.associateWith { "10" },
    val armourClassOverride: String = "",
    val speed: String = CharacterInput.DEFAULT_SPEED.toString(),
) {
    companion object {
        val ABILITY_SCORES = linkedMapOf(
            "strength" to "Strength",
            "dexterity" to "Dexterity",
            "constitution" to "Constitution",
            "intelligence" to "Intelligence",
            "wisdom" to "Wisdom",
            "charisma" to "Charisma",
        )

        fun from(sheet: CharacterSheet) = CharacterFormValues(
            name = sheet.name,
            species = sheet.species,
            characterClass = sheet.characterClass.label(),
            level = sheet.level.toString(),
            abilityScores = ABILITY_SCORES.keys.associateWith { sheet.abilityScores[it]?.score?.toString().orEmpty() },
            armourClassOverride = sheet.armourClassOverride?.toString().orEmpty(),
            speed = sheet.speed.toString(),
        )

        fun from(parameters: Parameters) = CharacterFormValues(
            name = parameters["name"].orEmpty(),
            species = parameters["species"].orEmpty(),
            characterClass = parameters["characterClass"] ?: parameters["class"].orEmpty(),
            level = parameters["level"].orEmpty(),
            abilityScores = ABILITY_SCORES.keys.associateWith { parameters[it].orEmpty() },
            armourClassOverride = parameters["armourClassOverride"].orEmpty(),
            speed = parameters["speed"].orEmpty(),
        )
    }

    fun toInput(): CharacterInput {
        fun score(key: String) = abilityScores[key]?.toIntOrNull() ?: 0
        return CharacterInput(
            name = name,
            species = species,
            characterClass = classOption(characterClass),
            level = level.toIntOrNull() ?: 0,
            abilityScores = CharacterInput.AbilityScoreInput(
                strength = score("strength"),
                dexterity = score("dexterity"),
                constitution = score("constitution"),
                intelligence = score("intelligence"),
                wisdom = score("wisdom"),
                charisma = score("charisma"),
            ),
            armourClassOverride = if (armourClassOverride.isBlank()) null else armourClassOverride.toIntOrNull() ?: -1,
            speed = if (speed.isBlank()) CharacterInput.DEFAULT_SPEED else speed.trim().toIntOrNull() ?: -1,
        )
    }
}
