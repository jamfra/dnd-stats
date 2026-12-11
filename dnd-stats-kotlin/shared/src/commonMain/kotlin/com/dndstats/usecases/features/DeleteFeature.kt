package com.dndstats.usecases.features

import com.dndstats.domain.hasFeature
import com.dndstats.domain.removeFeature
import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class DeleteFeature(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val featureId: Uuid)

    sealed interface Output {
        data object Deleted : Output

        data object CharacterNotFound : Output

        data object FeatureNotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.characterId) ?: return Output.CharacterNotFound
        if (!character.hasFeature(input.featureId)) return Output.FeatureNotFound
        val updated = store.update(input.characterId, character.removeFeature(input.featureId))
        return if (updated) Output.Deleted else Output.CharacterNotFound
    }
}
