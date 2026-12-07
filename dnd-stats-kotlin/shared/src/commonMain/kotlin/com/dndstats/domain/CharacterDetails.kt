package com.dndstats.domain

data class CharacterDetails(
    val name: String,
    val species: String,
    val characterClass: CharacterClass,
    val level: Int,
    val abilityScores: AbilityScores = AbilityScores.default(),
    val armourClassOverride: Int? = null,
    val speed: Int = DEFAULT_SPEED,
) {
    init {
        val errors = nameErrors(name) + speciesErrors(species) + levelErrors(level) +
            armourClassOverrideErrors(armourClassOverride) + speedErrors(speed)
        require(errors.isEmpty()) { "Invalid character details: $errors" }
    }

    companion object {
        const val MAX_NAME_LENGTH = 50
        const val MAX_SPECIES_LENGTH = 50
        val LEVEL_RANGE = 1..20
        val ARMOUR_CLASS_OVERRIDE_RANGE = 1..30
        const val DEFAULT_SPEED = 30
        const val SPEED_STEP = 5
        val SPEED_RANGE = 0..120

        fun validate(
            name: String,
            species: String,
            characterClass: String,
            level: Int,
            abilityScores: Validated<AbilityScores, CharacterError>,
            armourClassOverride: Int? = null,
            speed: Int = DEFAULT_SPEED,
        ): Validated<CharacterDetails, CharacterError> {
            val trimmedName = name.trim()
            val trimmedSpecies = species.trim()
            val parsedClass = CharacterClass.from(characterClass.trim())
            val errors = buildList {
                addAll(nameErrors(trimmedName))
                addAll(speciesErrors(trimmedSpecies))
                if (parsedClass == null) add(CharacterError.UnknownClass)
                addAll(levelErrors(level))
                if (abilityScores is Validated.Invalid) addAll(abilityScores.errors)
                addAll(armourClassOverrideErrors(armourClassOverride))
                addAll(speedErrors(speed))
            }
            if (parsedClass == null || abilityScores !is Validated.Valid || errors.isNotEmpty()) {
                return Validated.Invalid(errors)
            }
            return Validated.Valid(
                CharacterDetails(
                    trimmedName,
                    trimmedSpecies,
                    parsedClass,
                    level,
                    abilityScores.value,
                    armourClassOverride,
                    speed,
                ),
            )
        }

        private fun nameErrors(name: String): List<CharacterError> = when {
            name.isBlank() -> listOf(CharacterError.NameRequired)
            name.length > MAX_NAME_LENGTH -> listOf(CharacterError.NameTooLong(MAX_NAME_LENGTH))
            else -> emptyList()
        }

        private fun speciesErrors(species: String): List<CharacterError> =
            if (species.length > MAX_SPECIES_LENGTH) {
                listOf(
                    CharacterError.SpeciesTooLong(MAX_SPECIES_LENGTH)
                )
            } else {
                emptyList()
            }

        private fun levelErrors(level: Int): List<CharacterError> =
            if (level !in LEVEL_RANGE) listOf(CharacterError.LevelOutOfRange(LEVEL_RANGE)) else emptyList()

        private fun armourClassOverrideErrors(armourClassOverride: Int?): List<CharacterError> =
            if (armourClassOverride != null && armourClassOverride !in ARMOUR_CLASS_OVERRIDE_RANGE) {
                listOf(CharacterError.ArmourClassOverrideOutOfRange(ARMOUR_CLASS_OVERRIDE_RANGE))
            } else {
                emptyList()
            }

        private fun speedErrors(speed: Int): List<CharacterError> =
            if (speed in SPEED_RANGE && speed % SPEED_STEP == 0) {
                emptyList()
            } else {
                listOf(CharacterError.SpeedInvalid(SPEED_RANGE, SPEED_STEP))
            }
    }
}
