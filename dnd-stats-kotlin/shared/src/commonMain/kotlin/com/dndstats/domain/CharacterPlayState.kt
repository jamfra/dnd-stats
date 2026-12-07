package com.dndstats.domain

fun Character.withPlayState(playState: PlayState): Character = copy(playState = playState)

fun Character.currentHitPoints(): Int = (hitpoints() - playState.damageTaken).coerceAtLeast(0)

fun Character.temporaryHitPoints(): Int = playState.temporaryHitPoints
