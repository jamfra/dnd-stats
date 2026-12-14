package com.dndstats.domain

data class Vitality(
    val damageTaken: HitPoints = HitPoints.ZERO,
    val temporaryHitPoints: HitPoints = HitPoints.ZERO,
    val spentHitDice: Int = 0,
) {
    init {
        require(spentHitDice >= 0) { "Spent hit dice must not be negative: $spentHitDice" }
    }

    fun current(max: HitPoints): HitPoints = max - damageTaken

    fun remainingHitDice(level: Level): Int = level.value - spentHitDice

    fun takeDamage(amount: HitPointAmount, max: HitPoints): Vitality {
        val absorbed = minOf(HitPoints(amount.value), temporaryHitPoints)
        return copy(
            damageTaken = minOf(damageTaken + amount - absorbed, max),
            temporaryHitPoints = temporaryHitPoints - absorbed,
        )
    }

    fun heal(amount: HitPointAmount): Vitality = copy(damageTaken = damageTaken - amount)

    fun gainTemporaryHitPoints(amount: HitPointAmount): Vitality =
        copy(temporaryHitPoints = maxOf(temporaryHitPoints, HitPoints(amount.value)))

    fun spendHitDice(healing: List<HitPoints>): Vitality = copy(
        damageTaken = healing.fold(damageTaken) { taken, healed -> taken - healed },
        spentHitDice = spentHitDice + healing.size,
    )

    fun hitDiceRecoveredByLongRest(level: Level): Int = minOf(spentHitDice, (level.value / 2).coerceAtLeast(1))

    fun longRest(level: Level): Vitality = Vitality(spentHitDice = spentHitDice - hitDiceRecoveredByLongRest(level))

    internal fun fittedTo(max: HitPoints, level: Level): Vitality =
        copy(damageTaken = minOf(damageTaken, max), spentHitDice = spentHitDice.coerceAtMost(level.value))
}
