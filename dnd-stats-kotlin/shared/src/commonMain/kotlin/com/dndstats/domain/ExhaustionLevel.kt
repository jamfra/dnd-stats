package com.dndstats.domain

sealed interface ExhaustionError {
    data class OutOfRange(val range: IntRange) : ExhaustionError
}

data class ExhaustionLevel(val value: Int) {
    init {
        require(value in RANGE) { "Exhaustion level must be in $RANGE: $value" }
    }

    companion object {
        val RANGE = 0..6

        fun of(value: Int): Validated<ExhaustionLevel, ExhaustionError> =
            if (value in RANGE) Validated.Valid(ExhaustionLevel(value)) else Validated.Invalid(listOf(ExhaustionError.OutOfRange(RANGE)))
    }
}
