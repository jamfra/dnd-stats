package com.dndstats.usecases

import com.dndstats.domain.AbilityScores
import com.dndstats.domain.CharacterClass
import kotlin.uuid.Uuid

class EditCharacter(private val store: CharacterStore) {
    data class Input(
        val id: Uuid,
        val name: String,
        val species: String,
        val characterClass: String,
        val level: Int,
        val abilityScores: AbilityScoreInput,
        val armorClassOverride: Int? = null,
    ) {
        data class AbilityScoreInput(
            val strength: Int,
            val dexterity: Int,
            val constitution: Int,
            val intelligence: Int,
            val wisdom: Int,
            val charisma: Int,
        )
    }

    fun execute(input: Input) {
        val errors = mutableListOf<String>()

        if (input.name.isBlank()) {
            errors.add("Name is required")
        } else if (input.name.length > CharacterLimits.MAX_NAME_LENGTH) {
            errors.add("Name must be ${CharacterLimits.MAX_NAME_LENGTH} characters or fewer")
        }

        if (input.species.length > CharacterLimits.MAX_SPECIES_LENGTH) {
            errors.add("Species must be ${CharacterLimits.MAX_SPECIES_LENGTH} characters or fewer")
        }

        if (input.characterClass.isBlank() || CharacterClass.from(input.characterClass) == null) {
            errors.add("Class must be one of the 12 classes")
        }

        val levelRange = CharacterLimits.LEVEL_RANGE
        if (input.level !in levelRange) {
            errors.add("Level must be between ${levelRange.first} and ${levelRange.last}")
        }

        validateScore("Strength", input.abilityScores.strength, errors)
        validateScore("Dexterity", input.abilityScores.dexterity, errors)
        validateScore("Constitution", input.abilityScores.constitution, errors)
        validateScore("Intelligence", input.abilityScores.intelligence, errors)
        validateScore("Wisdom", input.abilityScores.wisdom, errors)
        validateScore("Charisma", input.abilityScores.charisma, errors)

        if (input.armorClassOverride != null && input.armorClassOverride !in CharacterLimits.ARMOUR_CLASS_OVERRIDE_RANGE) {
            val range = CharacterLimits.ARMOUR_CLASS_OVERRIDE_RANGE
            errors.add("Armor class override must be between ${range.first} and ${range.last}")
        }

        if (errors.isNotEmpty()) {
            throw ValidationException(errors)
        }

        val scores = input.abilityScores.let {
            AbilityScores(
                strength = it.strength,
                dexterity = it.dexterity,
                constitution = it.constitution,
                intelligence = it.intelligence,
                wisdom = it.wisdom,
                charisma = it.charisma,
            )
        }

        val character = store.get(input.id).withDetails(
            name = input.name.trim(),
            species = input.species.trim(),
            characterClass = input.characterClass.trim(),
            level = input.level,
            abilityScores = scores,
            armourClassOverride = input.armorClassOverride,
        )

        val updated = store.update(input.id, character)
        if (!updated) {
            throw CharacterNotFoundException(input.id)
        }
    }

    private fun validateScore(scoreName: String, value: Int, errors: MutableList<String>) {
        val range = CharacterLimits.ABILITY_SCORE_RANGE
        if (value !in range) {
            errors.add("$scoreName must be between ${range.first} and ${range.last}")
        }
    }
}
