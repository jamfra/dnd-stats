package com.dndstats.domain

import kotlin.uuid.Uuid

fun Character.hasFeature(id: Uuid): Boolean = features.any { it.id == id }

fun Character.feature(id: Uuid): Feature? = features.firstOrNull { it.id == id }

fun Character.addFeature(feature: Feature): Character = copy(features = features + feature, buildVersion = buildVersion + 1)

fun Character.replaceFeature(feature: Feature): Character {
    val replaced = features.map { if (it.id == feature.id) feature else it }
    val spentUses = clampSpentUses(playState.spentUses, replaced, details())
    return copy(features = replaced, playState = playState.copy(spentUses = spentUses), buildVersion = buildVersion + 1)
}

fun Character.removeFeature(id: Uuid): Character = copy(
    features = features.filterNot { it.id == id },
    playState = playState.copy(spentUses = playState.spentUses - id),
    buildVersion = buildVersion + 1,
)

fun Character.maxUses(feature: Feature): Int = feature.maxUses(details())

fun Character.remainingUses(feature: Feature): Int = maxUses(feature) - playState.spent(feature.id)

fun Character.spendUse(feature: Feature): Character? =
    if (remainingUses(feature) > 0) withPlayState(playState.spendUse(feature.id)) else null

fun Character.restoreUse(feature: Feature): Character = withPlayState(playState.restoreUse(feature.id))
