package com.dndstats.usecases.character

import com.dndstats.domain.CharacterError
import com.dndstats.domain.NameError

sealed interface CharacterInputError {
    data object NameRequired : CharacterInputError

    data class NameTooLong(val max: Int) : CharacterInputError

    data class SpeciesTooLong(val max: Int) : CharacterInputError

    data object UnknownClass : CharacterInputError

    data class LevelOutOfRange(val range: IntRange) : CharacterInputError

    data class AbilityScoreOutOfRange(val ability: String, val range: IntRange) : CharacterInputError

    data class ArmourClassOverrideOutOfRange(val range: IntRange) : CharacterInputError

    data class SpeedInvalid(val range: IntRange, val step: Int) : CharacterInputError
}

internal fun CharacterError.toInputError(): CharacterInputError = when (this) {
    is CharacterError.InvalidName -> when (error) {
        NameError.Required -> CharacterInputError.NameRequired
        is NameError.TooLong -> CharacterInputError.NameTooLong(error.max)
    }
    is CharacterError.SpeciesTooLong -> CharacterInputError.SpeciesTooLong(max)
    CharacterError.UnknownClass -> CharacterInputError.UnknownClass
    is CharacterError.LevelOutOfRange -> CharacterInputError.LevelOutOfRange(range)
    is CharacterError.AbilityScoreOutOfRange -> CharacterInputError.AbilityScoreOutOfRange(
        score.name.lowercase(),
        range
    )
    is CharacterError.ArmourClassOverrideOutOfRange -> CharacterInputError.ArmourClassOverrideOutOfRange(range)
    is CharacterError.SpeedInvalid -> CharacterInputError.SpeedInvalid(range, step)
}
