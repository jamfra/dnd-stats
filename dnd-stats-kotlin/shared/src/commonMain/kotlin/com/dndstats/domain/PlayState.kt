package com.dndstats.domain

data class PlayState(
    val damageTaken: Int = 0,
    val temporaryHitPoints: Int = 0,
    val conditions: Set<Condition> = emptySet(),
    val exhaustionLevel: Int = 0,
    val concentration: Concentration? = null,
) {
    init {
        require(exhaustionLevel in ExhaustionLevel.RANGE) {
            "Exhaustion level must be in ${ExhaustionLevel.RANGE}: $exhaustionLevel"
        }
        require(damageTaken >= 0) { "Damage taken must not be negative: $damageTaken" }
        require(temporaryHitPoints >= 0) { "Temporary hit points must not be negative: $temporaryHitPoints" }
    }
}
