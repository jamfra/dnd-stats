package com.dndstats.domain

import kotlin.uuid.Uuid

data class PlayState(
    val damageTaken: Int = 0,
    val temporaryHitPoints: Int = 0,
    val conditions: Set<Condition> = emptySet(),
    val exhaustionLevel: Int = 0,
    val concentration: Concentration? = null,
    val spentUses: Map<Uuid, Int> = emptyMap(),
    val combat: Combat? = null,
) {
    init {
        require(exhaustionLevel in ExhaustionLevel.RANGE) {
            "Exhaustion level must be in ${ExhaustionLevel.RANGE}: $exhaustionLevel"
        }
        require(damageTaken >= 0) { "Damage taken must not be negative: $damageTaken" }
        require(temporaryHitPoints >= 0) { "Temporary hit points must not be negative: $temporaryHitPoints" }
        require(spentUses.values.all { it > 0 }) { "Spent uses must be positive: $spentUses" }
    }

    fun spendUse(featureId: Uuid): PlayState = copy(spentUses = spentUses + (featureId to spent(featureId) + 1))

    fun restoreUse(featureId: Uuid): PlayState {
        val remaining = spent(featureId) - 1
        return copy(spentUses = if (remaining > 0) spentUses + (featureId to remaining) else spentUses - featureId)
    }

    fun spent(featureId: Uuid): Int = spentUses[featureId] ?: 0
}
