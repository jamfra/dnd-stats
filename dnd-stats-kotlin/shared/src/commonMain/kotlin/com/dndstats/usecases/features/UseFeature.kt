package com.dndstats.usecases.features

import com.dndstats.domain.Character
import com.dndstats.domain.Feature
import com.dndstats.domain.FeatureSpend
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Tick
import com.dndstats.domain.feature
import com.dndstats.domain.spendUse
import com.dndstats.domain.tick
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.Clock
import com.dndstats.usecases.Played
import com.dndstats.usecases.recordPlay
import com.dndstats.usecases.systemClock
import kotlin.uuid.Uuid

class UseFeature(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val characterId: Uuid, val featureId: Uuid)

    sealed interface Output {
        data object Used : Output

        data object NoUsesLeft : Output

        data object SlotSpent : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.characterId)
        val feature = character?.feature(input.featureId) ?: return Output.NotFound
        return spend(input.characterId, character, feature)
    }

    private fun spend(characterId: Uuid, character: Character, feature: Feature): Output =
        when (val spend = character.spendUse(feature)) {
            FeatureSpend.NoneLeft -> Output.NoUsesLeft
            is FeatureSpend.Spent -> when (val tick = spend.character.tick(feature.actionCost)) {
                Tick.SlotSpent -> Output.SlotSpent
                is Tick.Ticked -> record(characterId, character, tick.character, feature)
            }
        }

    private fun record(characterId: Uuid, before: Character, used: Character, feature: Feature): Output {
        val played = Played(used, PlayEvent.FeatureUsed(feature.name.value))
        return if (store.recordPlay(characterId, before, played, clock)) Output.Used else Output.NotFound
    }
}
