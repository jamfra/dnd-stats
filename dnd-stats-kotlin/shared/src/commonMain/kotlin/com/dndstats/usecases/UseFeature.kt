package com.dndstats.usecases

import com.dndstats.domain.Character
import com.dndstats.domain.Feature
import com.dndstats.domain.Tick
import com.dndstats.domain.feature
import com.dndstats.domain.spendUse
import com.dndstats.domain.tick
import kotlin.uuid.Uuid

class UseFeature(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val featureId: Uuid)

    sealed interface Output {
        data object Used : Output

        data object NoUsesLeft : Output

        data object SlotSpent : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output {
        val character = store.get(input.characterId)
        val feature = character?.feature(input.featureId) ?: return Output.NotFound
        return spend(input.characterId, character, feature)
    }

    private fun spend(characterId: Uuid, character: Character, feature: Feature): Output {
        val spent = character.spendUse(feature) ?: return Output.NoUsesLeft
        val ticked = when (val tick = spent.tick(feature.actionCost)) {
            Tick.SlotSpent -> return Output.SlotSpent
            is Tick.Ticked -> tick.character
        }
        return if (store.update(characterId, ticked)) Output.Used else Output.NotFound
    }
}
