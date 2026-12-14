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

sealed interface FeatureUse {
    data class Used(val character: Character) : FeatureUse

    data object NoneLeft : FeatureUse

    data object SlotSpent : FeatureUse
}

fun Character.useFeature(feature: Feature): FeatureUse {
    if (remainingUses(feature) <= 0) return FeatureUse.NoneLeft
    return when (val tick = tick(feature.actionCost)) {
        Tick.SlotSpent -> FeatureUse.SlotSpent
        is Tick.Ticked -> FeatureUse.Used(tick.character.withPlayState(tick.character.playState.spendUse(feature.id)))
    }
}

fun Character.restoreUse(feature: Feature): Character = withPlayState(playState.restoreUse(feature.id))
