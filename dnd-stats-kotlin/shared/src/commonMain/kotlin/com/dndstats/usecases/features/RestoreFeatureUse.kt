package com.dndstats.usecases.features

import com.dndstats.domain.FeatureRestore
import com.dndstats.domain.PlayEvent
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
        val character = store.get(input.characterId) ?: return Output.NotFound
        val restore = character.restoreUse(input.featureId) as? FeatureRestore.Restored ?: return Output.NotFound
        val played = Played(restore.character, PlayEvent.FeatureRestored(restore.feature.name))
        return if (store.recordPlay(input.characterId, character, played, clock)) Output.Restored else Output.NotFound
    }
}
