package com.dndstats.domain

data class PlayState(
    val damageTaken: Int = 0,
    val temporaryHitPoints: Int = 0,
) {
    init {
        require(damageTaken >= 0) { "Damage taken must not be negative: $damageTaken" }
        require(temporaryHitPoints >= 0) { "Temporary hit points must not be negative: $temporaryHitPoints" }
    }
}
