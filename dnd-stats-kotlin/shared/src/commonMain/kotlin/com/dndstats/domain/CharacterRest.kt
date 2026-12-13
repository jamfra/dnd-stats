package com.dndstats.domain

data class RestSummary(
    val hitPointsBefore: HitPoints,
    val hitPointsAfter: HitPoints,
    val hitDieHealing: List<HitPoints>,
    val hitDiceSpent: Int,
    val hitDiceRecovered: Int,
    val featuresRecovered: List<Feature>,
    val slotsRecovered: List<SpellLevel>,
    val exhaustionBefore: ExhaustionLevel,
    val exhaustionAfter: ExhaustionLevel,
    val combatEnded: Boolean,
)

data class Rest(val character: Character, val summary: RestSummary)

sealed interface RestError {
    data class RollOutOfRange(val index: Int, val range: IntRange) : RestError

    data class NotEnoughHitDice(val remaining: Int) : RestError
}

fun Character.hitDie(): Die = details.characterClass.hitDie

fun Character.remainingHitDice(): Int = details.level.value - playState.spentHitDice

fun Character.shortRest(rolls: List<Int>): Validated<Rest, RestError> {
    val errors = shortRestErrors(rolls)
    if (errors.isNotEmpty()) return Validated.Invalid(errors)
    val constitution = details.abilityScores.get(ScoreName.CONSTITUTION).modifier
    val healing = rolls.map { HitPoints((it + constitution).coerceAtLeast(0)) }
    val recovery = Recovery(
        healing = healing,
        hitDiceSpent = rolls.size,
        hitDiceRecovered = 0,
        features = features.filter { it.recharge == Recharge.SHORT_REST },
        slots = if (details.characterClass.casterType == CasterType.PACT) playState.spentSlots.keys else emptySet(),
    )
    val rested = withPlayState(
        playState.copy(
            damageTaken = healing.fold(playState.damageTaken) { taken, healed -> taken - healed },
            spentHitDice = playState.spentHitDice + rolls.size,
            spentUses = playState.spentUses - recovery.features.map { it.id }.toSet(),
            spentSlots = playState.spentSlots - recovery.slots,
            combat = null,
        ),
    )
    return Validated.Valid(Rest(rested, summarise(rested, recovery)))
}

fun Character.longRest(): Rest {
    val recovered = minOf(playState.spentHitDice, (details.level.value / 2).coerceAtLeast(1))
    val rested = withPlayState(
        playState.copy(
            damageTaken = HitPoints.ZERO,
            temporaryHitPoints = HitPoints.ZERO,
            spentHitDice = playState.spentHitDice - recovered,
            spentUses = emptyMap(),
            spentSlots = emptyMap(),
            exhaustionLevel = playState.exhaustionLevel.recovered(),
            combat = null,
            session = playState.session + 1,
        ),
    )
    return Rest(rested, summarise(rested, Recovery(emptyList(), 0, recovered, features, playState.spentSlots.keys)))
}

private class Recovery(
    val healing: List<HitPoints>,
    val hitDiceSpent: Int,
    val hitDiceRecovered: Int,
    val features: List<Feature>,
    val slots: Set<SpellLevel>,
)

private fun Character.shortRestErrors(rolls: List<Int>): List<RestError> {
    val range = 1..hitDie().sides
    val rollErrors = rolls.mapIndexedNotNull { index, roll -> if (roll in range) null else RestError.RollOutOfRange(index, range) }
    return when {
        rollErrors.isNotEmpty() -> rollErrors
        rolls.size > remainingHitDice() -> listOf(RestError.NotEnoughHitDice(remainingHitDice()))
        else -> emptyList()
    }
}

private fun Character.summarise(rested: Character, recovery: Recovery) = RestSummary(
    hitPointsBefore = currentHitPoints(),
    hitPointsAfter = rested.currentHitPoints(),
    hitDieHealing = recovery.healing,
    hitDiceSpent = recovery.hitDiceSpent,
    hitDiceRecovered = recovery.hitDiceRecovered,
    featuresRecovered = recovery.features.filter { playState.spent(it.id) > 0 },
    slotsRecovered = recovery.slots.sorted(),
    exhaustionBefore = playState.exhaustionLevel,
    exhaustionAfter = rested.playState.exhaustionLevel,
    combatEnded = playState.combat != null,
)
