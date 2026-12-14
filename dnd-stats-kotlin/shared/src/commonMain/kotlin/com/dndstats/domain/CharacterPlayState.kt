package com.dndstats.domain

fun Character.currentHitPoints(): HitPoints = playState.vitality.current(maxHitPoints())

fun Character.temporaryHitPoints(): HitPoints = playState.vitality.temporaryHitPoints

fun Character.takeDamage(amount: HitPointAmount): Character = withVitality(playState.vitality.takeDamage(amount, maxHitPoints()))

fun Character.heal(amount: HitPointAmount): Character = withVitality(playState.vitality.heal(amount))

fun Character.gainTemporaryHitPoints(amount: HitPointAmount): Character =
    withVitality(playState.vitality.gainTemporaryHitPoints(amount))

private fun Character.withVitality(vitality: Vitality): Character = withPlayState(playState.copy(vitality = vitality))

fun Character.addCondition(condition: Condition): Character =
    withPlayState(playState.copy(conditions = playState.conditions + condition))

fun Character.removeCondition(condition: Condition): Character =
    withPlayState(playState.copy(conditions = playState.conditions - condition))

fun Character.withExhaustion(level: ExhaustionLevel): Character =
    withPlayState(playState.copy(exhaustionLevel = level))

fun Character.startConcentrating(concentration: Concentration): Character =
    withPlayState(playState.copy(concentration = concentration))

fun Character.stopConcentrating(): Character = withPlayState(playState.copy(concentration = null))
