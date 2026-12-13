package com.dndstats.usecases.features

import com.dndstats.domain.feature
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.sheet.FeatureSummary
import com.dndstats.usecases.sheet.toSummary
import kotlin.uuid.Uuid

class GetFeature(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val featureId: Uuid)

    sealed interface Output {
        data class Found(val feature: FeatureSummary, val characterName: String) : Output

        data object CharacterNotFound : Output

        data object FeatureNotFound : Output
    }

    fun execute(input: Input): Output {
        val character = store.get(input.characterId) ?: return Output.CharacterNotFound
        val feature = character.feature(input.featureId) ?: return Output.FeatureNotFound
        return Output.Found(feature.toSummary(character), character.details.name.value)
    }
}
