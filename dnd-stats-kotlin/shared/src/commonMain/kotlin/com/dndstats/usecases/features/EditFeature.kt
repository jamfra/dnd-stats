package com.dndstats.usecases.features

import com.dndstats.domain.Feature
import com.dndstats.domain.Validated
import com.dndstats.domain.hasFeature
import com.dndstats.domain.replaceFeature
import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class EditFeature(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val featureId: Uuid, val feature: FeatureInput)

    sealed interface Output {
        data object Edited : Output

        data class Invalid(val errors: List<FeatureInputError>) : Output

        data object CharacterNotFound : Output

        data object FeatureNotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output = when (val feature = input.feature.toFeature(input.featureId)) {
        is Validated.Invalid -> Output.Invalid(feature.errors)
        is Validated.Valid -> replace(input.characterId, feature.value)
    }

    private fun replace(characterId: Uuid, feature: Feature): Output {
        val character = store.get(characterId) ?: return Output.CharacterNotFound
        if (!character.hasFeature(feature.id)) return Output.FeatureNotFound
        return if (store.update(characterId, character.replaceFeature(feature))) Output.Edited else Output.CharacterNotFound
    }
}
