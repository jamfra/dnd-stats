package com.dndstats.usecases

import com.dndstats.domain.HitPointAmountError

sealed interface HitPointInputError {
    data object NotPositive : HitPointInputError
}

internal fun HitPointAmountError.toInputError(): HitPointInputError = when (this) {
    HitPointAmountError.NotPositive -> HitPointInputError.NotPositive
}
