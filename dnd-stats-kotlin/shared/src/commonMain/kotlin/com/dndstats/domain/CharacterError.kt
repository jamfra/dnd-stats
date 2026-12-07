package com.dndstats.domain

sealed interface CharacterError {
    data object NameRequired : CharacterError

    data class NameTooLong(val max: Int) : CharacterError

    data class SpeciesTooLong(val max: Int) : CharacterError

    data object UnknownClass : CharacterError

    data class LevelOutOfRange(val range: IntRange) : CharacterError

    data class AbilityScoreOutOfRange(val score: ScoreName, val range: IntRange) : CharacterError

    data class ArmourClassOverrideOutOfRange(val range: IntRange) : CharacterError

    data class SpeedInvalid(val range: IntRange, val step: Int) : CharacterError
}
