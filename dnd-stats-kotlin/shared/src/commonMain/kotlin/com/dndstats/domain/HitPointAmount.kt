package com.dndstats.domain

sealed interface HitPointAmountError {
    data object NotPositive : HitPointAmountError
}

data class HitPointAmount(val value: Int) {
    init {
        require(value >= 1) { "Hit point amount must be at least 1: $value" }
    }

    companion object {
        fun of(value: Int): Validated<HitPointAmount, HitPointAmountError> =
            if (value >= 1) Validated.Valid(HitPointAmount(value)) else Validated.Invalid(listOf(HitPointAmountError.NotPositive))
    }
}
