package com.dndstats.domain

fun Character.withPlayState(playState: PlayState): Character = copy(playState = playState)

fun Character.currentHitPoints(): Int = (hitpoints() - playState.damageTaken).coerceAtLeast(0)

fun Character.temporaryHitPoints(): Int = playState.temporaryHitPoints

fun Character.takeDamage(amount: HitPointAmount): Character {
    val absorbed = minOf(amount.value, playState.temporaryHitPoints)
    val damageTaken = (playState.damageTaken + amount.value - absorbed).coerceAtMost(hitpoints())
    return withPlayState(
        playState.copy(damageTaken = damageTaken, temporaryHitPoints = playState.temporaryHitPoints - absorbed)
    )
}

fun Character.heal(amount: HitPointAmount): Character =
    withPlayState(playState.copy(damageTaken = (playState.damageTaken - amount.value).coerceAtLeast(0)))

fun Character.gainTemporaryHitPoints(amount: HitPointAmount): Character =
    withPlayState(playState.copy(temporaryHitPoints = maxOf(playState.temporaryHitPoints, amount.value)))

fun Character.addCondition(condition: Condition): Character =
    withPlayState(playState.copy(conditions = playState.conditions + condition))

fun Character.removeCondition(condition: Condition): Character =
    withPlayState(playState.copy(conditions = playState.conditions - condition))

fun Character.withExhaustion(level: ExhaustionLevel): Character =
    withPlayState(playState.copy(exhaustionLevel = level.value))

fun Character.startConcentrating(concentration: Concentration): Character =
    withPlayState(playState.copy(concentration = concentration))

fun Character.stopConcentrating(): Character = withPlayState(playState.copy(concentration = null))
