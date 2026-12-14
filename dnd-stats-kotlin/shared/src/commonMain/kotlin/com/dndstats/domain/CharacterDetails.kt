package com.dndstats.domain

data class CharacterDetails(
    val name: Name,
    val species: Species,
    val characterClass: CharacterClass,
    val level: Level,
    val abilityScores: AbilityScores = AbilityScores.default(),
    val armourClassOverride: Int? = null,
    val speed: Feet = DEFAULT_SPEED,
) {
    init {
        val errors = armourClassOverrideErrors(armourClassOverride) + speedErrors(speed.value)
        require(errors.isEmpty()) { "Invalid character details: $errors" }
    }

    companion object {
        val ARMOUR_CLASS_OVERRIDE_RANGE = 1..30
        val DEFAULT_SPEED = Feet(30)
        val SPEED_RANGE = 0..120

        fun validate(
            name: String,
            species: String,
            characterClass: CharacterClass?,
            level: Int,
            abilityScores: Map<ScoreName, Int>,
            armourClassOverride: Int? = null,
            speed: Int = DEFAULT_SPEED.value,
        ): Validated<CharacterDetails, CharacterError> = validate {
            val validName = field(Name.of(name).mapErrors(CharacterError::InvalidName))
            val validSpecies = required(Species.parse(species), CharacterError.SpeciesTooLong(Species.MAX_LENGTH))
            val validClass = required(characterClass, CharacterError.UnknownClass)
            val validLevel = required(Level.parse(level), CharacterError.LevelOutOfRange(Level.RANGE))
            val validScores = field(AbilityScores.validate(abilityScores))
            check(armourClassOverrideErrors(armourClassOverride))
            val validSpeed = required(parseSpeed(speed), CharacterError.SpeedInvalid(SPEED_RANGE, Feet.STEP))
            build {
                CharacterDetails(validName(), validSpecies(), validClass(), validLevel(), validScores(), armourClassOverride, validSpeed())
            }
        }

        private fun armourClassOverrideErrors(armourClassOverride: Int?): List<CharacterError> =
            if (armourClassOverride != null && armourClassOverride !in ARMOUR_CLASS_OVERRIDE_RANGE) {
                listOf(CharacterError.ArmourClassOverrideOutOfRange(ARMOUR_CLASS_OVERRIDE_RANGE))
            } else {
                emptyList()
            }

        private fun parseSpeed(speed: Int): Feet? = Feet.parse(speed)?.takeIf { speed in SPEED_RANGE }

        private fun speedErrors(speed: Int): List<CharacterError> =
            if (parseSpeed(speed) != null) emptyList() else listOf(CharacterError.SpeedInvalid(SPEED_RANGE, Feet.STEP))
    }
}
