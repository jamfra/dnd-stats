package com.dndstats.usecases.features

import com.dndstats.domain.Feature
import com.dndstats.domain.Validated
import com.dndstats.domain.addFeature
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.change
import kotlin.uuid.Uuid

class AddFeature(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val feature: FeatureInput)

    sealed interface Output {
        data class Added(val featureId: Uuid) : Output

        data class Invalid(val errors: List<FeatureInputError>) : Output

        data object CharacterNotFound : Output
    }

    fun execute(input: Input): Output = when (val feature = input.feature.toFeature(Uuid.random())) {
        is Validated.Invalid -> Output.Invalid(feature.errors)
        is Validated.Valid -> add(input.characterId, feature.value)
    }

    private fun add(characterId: Uuid, feature: Feature): Output =
        if (store.change(characterId) { it.addFeature(feature) }) Output.Added(feature.id) else Output.CharacterNotFound
}
