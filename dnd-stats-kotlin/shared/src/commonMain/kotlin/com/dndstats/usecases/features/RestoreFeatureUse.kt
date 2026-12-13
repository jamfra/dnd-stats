package com.dndstats.usecases.features

import com.dndstats.domain.PlayEvent
import com.dndstats.domain.feature
import com.dndstats.domain.restoreUse
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.Clock
import com.dndstats.usecases.Played
import com.dndstats.usecases.recordPlay
import com.dndstats.usecases.systemClock
import kotlin.uuid.Uuid

class RestoreFeatureUse(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val characterId: Uuid, val featureId: Uuid)

    sealed interface Output {
        data object Restored : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.characterId)
        val feature = character?.feature(input.featureId) ?: return Output.NotFound
        val played = Played(character.restoreUse(feature), PlayEvent.FeatureRestored(feature.name.value))
        return if (store.recordPlay(input.characterId, character, played, clock)) Output.Restored else Output.NotFound
    }
}
