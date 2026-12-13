package com.dndstats.domain

import kotlin.uuid.Uuid

fun Character.hasFeature(id: Uuid): Boolean = features.any { it.id == id }

fun Character.feature(id: Uuid): Feature? = features.firstOrNull { it.id == id }

fun Character.addFeature(feature: Feature): Character = rebuild(features = features + feature)

fun Character.replaceFeature(feature: Feature): Character =
    rebuild(features = features.map { if (it.id == feature.id) feature else it })

fun Character.removeFeature(id: Uuid): Character = rebuild(features = features.filterNot { it.id == id })

fun Character.maxUses(feature: Feature): Int = feature.maxUses(details)

fun Character.remainingUses(feature: Feature): Int = maxUses(feature) - playState.spent(feature.id)

sealed interface FeatureSpend {
    data class Spent(val character: Character) : FeatureSpend

    data object NoneLeft : FeatureSpend
}

fun Character.spendUse(feature: Feature): FeatureSpend = if (remainingUses(feature) > 0) {
    FeatureSpend.Spent(withPlayState(playState.spendUse(feature.id)))
} else {
    FeatureSpend.NoneLeft
}

fun Character.restoreUse(feature: Feature): Character = withPlayState(playState.restoreUse(feature.id))
