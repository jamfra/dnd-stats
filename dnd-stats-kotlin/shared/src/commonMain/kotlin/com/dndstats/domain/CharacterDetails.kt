package com.dndstats.domain

data class CharacterDetails(
    val name: Name,
    val species: String,
    val characterClass: CharacterClass,
    val level: Level,
    val abilityScores: AbilityScores = AbilityScores.default(),
    val armourClassOverride: Int? = null,
    val speed: Feet = DEFAULT_SPEED,
) {
    init {
        val errors = speciesErrors(species) +
            armourClassOverrideErrors(armourClassOverride) + speedErrors(speed.value)
        require(errors.isEmpty()) { "Invalid character details: $errors" }
    }

    companion object {
        const val MAX_SPECIES_LENGTH = 50
        val ARMOUR_CLASS_OVERRIDE_RANGE = 1..30
        val DEFAULT_SPEED = Feet(30)
        val SPEED_RANGE = 0..120

        fun validate(
            name: String,
            species: String,
            characterClass: CharacterClass?,
            level: Int,
            abilityScores: Validated<AbilityScores, CharacterError>,
            armourClassOverride: Int? = null,
            speed: Int = DEFAULT_SPEED.value,
        ): Validated<CharacterDetails, CharacterError> {
            val validName = Name.of(name)
            val validLevel = Level.parse(level)
            val trimmedSpecies = species.trim()
            val parsedClass = characterClass
            val errors = buildList {
                addAll(validName.errorsOrEmpty())
                addAll(speciesErrors(trimmedSpecies))
                if (parsedClass == null) add(CharacterError.UnknownClass)
                if (validLevel == null) add(CharacterError.LevelOutOfRange(Level.RANGE))
                if (abilityScores is Validated.Invalid) addAll(abilityScores.errors)
                addAll(armourClassOverrideErrors(armourClassOverride))
                addAll(speedErrors(speed))
            }
            if (errors.isNotEmpty()) return Validated.Invalid(errors)
            return Validated.Valid(
                CharacterDetails(
                    checkNotNull(validName.valueOrNull()),
                    trimmedSpecies,
                    checkNotNull(parsedClass),
                    checkNotNull(validLevel),
                    checkNotNull(abilityScores.valueOrNull()),
                    armourClassOverride,
                    checkNotNull(Feet.parse(speed)),
                ),
            )
        }

        private fun speciesErrors(species: String): List<CharacterError> =
            if (species.length > MAX_SPECIES_LENGTH) {
                listOf(
                    CharacterError.SpeciesTooLong(MAX_SPECIES_LENGTH)
                )
            } else {
                emptyList()
            }

        private fun armourClassOverrideErrors(armourClassOverride: Int?): List<CharacterError> =
            if (armourClassOverride != null && armourClassOverride !in ARMOUR_CLASS_OVERRIDE_RANGE) {
                listOf(CharacterError.ArmourClassOverrideOutOfRange(ARMOUR_CLASS_OVERRIDE_RANGE))
            } else {
                emptyList()
            }

        private fun speedErrors(speed: Int): List<CharacterError> =
            if (speed in SPEED_RANGE && Feet.parse(speed) != null) {
                emptyList()
            } else {
                listOf(CharacterError.SpeedInvalid(SPEED_RANGE, Feet.STEP))
            }
    }
}
