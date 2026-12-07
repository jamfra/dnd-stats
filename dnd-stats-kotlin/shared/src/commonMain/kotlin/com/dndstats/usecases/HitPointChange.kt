package com.dndstats.usecases

import com.dndstats.domain.Character
import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.Validated
import com.dndstats.domain.gainTemporaryHitPoints
import com.dndstats.domain.heal
import com.dndstats.domain.mapErrors
import com.dndstats.domain.takeDamage

enum class HitPointChange {
    DAMAGE,
    HEALING,
    TEMPORARY_HIT_POINTS,
}

internal fun hitPointAmount(amount: Int): Validated<HitPointAmount, HitPointInputError> =
    HitPointAmount.of(amount).mapErrors { it.toInputError() }

internal fun Character.apply(change: HitPointChange, amount: HitPointAmount): Character = when (change) {
    HitPointChange.DAMAGE -> takeDamage(amount)
    HitPointChange.HEALING -> heal(amount)
    HitPointChange.TEMPORARY_HIT_POINTS -> gainTemporaryHitPoints(amount)
}
