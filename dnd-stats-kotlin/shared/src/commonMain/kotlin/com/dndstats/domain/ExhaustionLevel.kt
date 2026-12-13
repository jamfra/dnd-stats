package com.dndstats.domain

sealed interface ExhaustionError {
    data class OutOfRange(val range: IntRange) : ExhaustionError
}

data class ExhaustionLevel(val value: Int) {
    init {
        require(value in RANGE) { "Exhaustion level must be in $RANGE: $value" }
    }

    fun recovered(): ExhaustionLevel = ExhaustionLevel((value - 1).coerceAtLeast(RANGE.first))

    companion object {
        val RANGE = 0..6
        val NONE = ExhaustionLevel(RANGE.first)

        fun of(value: Int): Validated<ExhaustionLevel, ExhaustionError> =
            if (value in RANGE) Validated.Valid(ExhaustionLevel(value)) else Validated.Invalid(listOf(ExhaustionError.OutOfRange(RANGE)))
    }
}
