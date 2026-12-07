package com.dndstats.usecases

import com.dndstats.domain.feature
import com.dndstats.domain.restoreUse
import kotlin.uuid.Uuid

class RestoreFeatureUse(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val featureId: Uuid)

    sealed interface Output {
        data object Restored : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output {
        val character = store.get(input.characterId)
        val feature = character?.feature(input.featureId) ?: return Output.NotFound
        return if (store.update(input.characterId, character.restoreUse(feature))) Output.Restored else Output.NotFound
    }
}
