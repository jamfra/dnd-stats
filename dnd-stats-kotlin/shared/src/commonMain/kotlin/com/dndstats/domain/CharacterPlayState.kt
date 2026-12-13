package com.dndstats.domain

internal fun Character.withPlayState(playState: PlayState): Character = copy(playState = playState)

fun Character.currentHitPoints(): HitPoints = hitpoints() - playState.damageTaken

fun Character.temporaryHitPoints(): HitPoints = playState.temporaryHitPoints

fun Character.takeDamage(amount: HitPointAmount): Character {
    val absorbed = minOf(HitPoints(amount.value), playState.temporaryHitPoints)
    val damageTaken = minOf(playState.damageTaken + amount - absorbed, hitpoints())
    return withPlayState(
        playState.copy(damageTaken = damageTaken, temporaryHitPoints = playState.temporaryHitPoints - absorbed)
    )
}

fun Character.heal(amount: HitPointAmount): Character =
    withPlayState(playState.copy(damageTaken = playState.damageTaken - amount))

fun Character.gainTemporaryHitPoints(amount: HitPointAmount): Character =
    withPlayState(playState.copy(temporaryHitPoints = maxOf(playState.temporaryHitPoints, HitPoints(amount.value))))

fun Character.addCondition(condition: Condition): Character =
    withPlayState(playState.copy(conditions = playState.conditions + condition))

fun Character.removeCondition(condition: Condition): Character =
    withPlayState(playState.copy(conditions = playState.conditions - condition))

fun Character.withExhaustion(level: ExhaustionLevel): Character =
    withPlayState(playState.copy(exhaustionLevel = level))

fun Character.startConcentrating(concentration: Concentration): Character =
    withPlayState(playState.copy(concentration = concentration))

fun Character.stopConcentrating(): Character = withPlayState(playState.copy(concentration = null))
