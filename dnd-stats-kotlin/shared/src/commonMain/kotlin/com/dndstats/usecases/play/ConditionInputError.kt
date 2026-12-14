package com.dndstats.usecases.play

import com.dndstats.domain.Concentration
import com.dndstats.domain.ConcentrationError
import com.dndstats.domain.Condition
import com.dndstats.domain.ExhaustionError
import com.dndstats.domain.ExhaustionLevel
import com.dndstats.domain.Validated
import com.dndstats.domain.mapErrors

sealed interface ConditionInputError {
    data object UnknownCondition : ConditionInputError

    data class ExhaustionOutOfRange(val range: IntRange) : ConditionInputError

    data class ConcentrationLabelTooLong(val max: Int) : ConditionInputError
}

object Conditions {
    val AVAILABLE: List<String> = Condition.entries.map { it.label }
}

internal val Condition.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }

internal fun condition(name: String): Validated<Condition, ConditionInputError> {
    val condition = Condition.parse(name.trim()) ?: return Validated.Invalid(listOf(ConditionInputError.UnknownCondition))
    return Validated.Valid(condition)
}

internal fun exhaustionLevel(level: Int): Validated<ExhaustionLevel, ConditionInputError> =
    ExhaustionLevel.of(level).mapErrors { error ->
        when (error) {
            is ExhaustionError.OutOfRange -> ConditionInputError.ExhaustionOutOfRange(error.range)
        }
    }

internal fun concentration(label: String?): Validated<Concentration, ConditionInputError> =
    Concentration.of(label).mapErrors { error ->
        when (error) {
            is ConcentrationError.LabelTooLong -> ConditionInputError.ConcentrationLabelTooLong(error.max)
        }
    }
