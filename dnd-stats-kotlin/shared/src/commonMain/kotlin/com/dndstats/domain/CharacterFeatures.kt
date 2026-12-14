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
    data class Used(val character: Character, val feature: Feature) : FeatureUse

    data object NoneLeft : FeatureUse

    data object SlotSpent : FeatureUse

    data object NotFound : FeatureUse
}

fun Character.useFeature(id: Uuid): FeatureUse {
    val feature = feature(id) ?: return FeatureUse.NotFound
    if (remainingUses(feature) <= 0) return FeatureUse.NoneLeft
    return when (val attempt = takeAction(feature.actionCost)) {
        ActionAttempt.SlotAlreadyUsed -> FeatureUse.SlotSpent
        is ActionAttempt.Taken -> FeatureUse.Used(attempt.character.withPlayState(attempt.character.playState.spendUse(id)), feature)
    }
}

sealed interface FeatureRestore {
    data class Restored(val character: Character, val feature: Feature) : FeatureRestore

    data object NotFound : FeatureRestore
}

fun Character.restoreUse(id: Uuid): FeatureRestore {
    val feature = feature(id) ?: return FeatureRestore.NotFound
    return FeatureRestore.Restored(withPlayState(playState.restoreUse(id)), feature)
}
