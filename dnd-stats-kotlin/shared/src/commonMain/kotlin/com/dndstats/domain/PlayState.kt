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
    val spentSlots: Map<Int, Int> = emptyMap(),
    val spentHitDice: Int = 0,
    val session: Int = 1,
) {
    init {
        require(exhaustionLevel in ExhaustionLevel.RANGE) {
            "Exhaustion level must be in ${ExhaustionLevel.RANGE}: $exhaustionLevel"
        }
        require(damageTaken >= 0) { "Damage taken must not be negative: $damageTaken" }
        require(temporaryHitPoints >= 0) { "Temporary hit points must not be negative: $temporaryHitPoints" }
        require(spentUses.values.all { it > 0 }) { "Spent uses must be positive: $spentUses" }
        require(spentSlots.values.all { it > 0 }) { "Spent slots must be positive: $spentSlots" }
        require(spentHitDice >= 0) { "Spent hit dice must not be negative: $spentHitDice" }
        require(session >= 1) { "Session must be at least 1: $session" }
    }

    fun spentSlot(level: Int): Int = spentSlots[level] ?: 0

    fun spendSlot(level: Int): PlayState = copy(spentSlots = spentSlots + (level to spentSlot(level) + 1))

    fun restoreSlot(level: Int): PlayState {
        val remaining = spentSlot(level) - 1
        return copy(spentSlots = if (remaining > 0) spentSlots + (level to remaining) else spentSlots - level)
    }

    fun spendUse(featureId: Uuid): PlayState = copy(spentUses = spentUses + (featureId to spent(featureId) + 1))

    fun restoreUse(featureId: Uuid): PlayState {
        val remaining = spent(featureId) - 1
        return copy(spentUses = if (remaining > 0) spentUses + (featureId to remaining) else spentUses - featureId)
    }

    fun spent(featureId: Uuid): Int = spentUses[featureId] ?: 0
}
