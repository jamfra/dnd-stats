package com.dndstats.usecases.rest

import com.dndstats.domain.Character
import com.dndstats.domain.Rest
import com.dndstats.domain.RestError
import com.dndstats.domain.RestSummary
import com.dndstats.domain.Validated
import com.dndstats.domain.longRest
import com.dndstats.domain.shortRest

enum class RestKind { SHORT, LONG }

data class RestOutcome(
    val hitPointsBefore: Int,
    val hitPointsAfter: Int,
    val hitDieHealing: List<Int>,
    val hitDiceSpent: Int,
    val hitDiceRecovered: Int,
    val featuresRecovered: List<String>,
    val slotsRecovered: List<Int>,
    val exhaustionBefore: Int,
    val exhaustionAfter: Int,
    val combatEnded: Boolean,
)

sealed interface RestInputError {
    data class RollOutOfRange(val index: Int, val range: IntRange) : RestInputError
}

internal sealed interface RestAttempt {
    data class Done(val rest: Rest) : RestAttempt

    data class Invalid(val errors: List<RestInputError>) : RestAttempt

    data object NoHitDiceLeft : RestAttempt
}

internal fun Character.rest(kind: RestKind, rolls: List<Int>): RestAttempt = when (kind) {
    RestKind.LONG -> RestAttempt.Done(longRest())
    RestKind.SHORT -> when (val rest = shortRest(rolls)) {
        is Validated.Valid -> RestAttempt.Done(rest.value)
        is Validated.Invalid -> rest.errors.toAttempt()
    }
}

private fun List<RestError>.toAttempt(): RestAttempt {
    if (any { it is RestError.NotEnoughHitDice }) return RestAttempt.NoHitDiceLeft
    val rollErrors = filterIsInstance<RestError.RollOutOfRange>().map { RestInputError.RollOutOfRange(it.index, it.range) }
    return RestAttempt.Invalid(rollErrors)
}

internal fun RestSummary.toOutcome() = RestOutcome(
    hitPointsBefore = hitPointsBefore.value,
    hitPointsAfter = hitPointsAfter.value,
    hitDieHealing = hitDieHealing.map { it.value },
    hitDiceSpent = hitDiceSpent,
    hitDiceRecovered = hitDiceRecovered,
    featuresRecovered = featuresRecovered.map { it.name.value },
    slotsRecovered = slotsRecovered.map { it.value },
    exhaustionBefore = exhaustionBefore.value,
    exhaustionAfter = exhaustionAfter.value,
    combatEnded = combatEnded,
)
