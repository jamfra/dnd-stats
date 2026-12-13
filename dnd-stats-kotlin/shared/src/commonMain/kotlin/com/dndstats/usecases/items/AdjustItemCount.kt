package com.dndstats.usecases.items

import com.dndstats.domain.PlayEvent
import com.dndstats.domain.adjustItemCount
import com.dndstats.domain.item
import com.dndstats.domain.itemCount
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.Clock
import com.dndstats.usecases.Played
import com.dndstats.usecases.recordPlay
import com.dndstats.usecases.systemClock
import kotlin.uuid.Uuid

class AdjustItemCount(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val characterId: Uuid, val itemId: Uuid, val delta: Int)

    sealed interface Output {
        data object Adjusted : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.characterId)
        val item = character?.item(input.itemId) ?: return Output.NotFound
        val adjusted = character.adjustItemCount(item, input.delta)
        val event = PlayEvent.ItemCountChanged(item.name.value, character.itemCount(item), adjusted.itemCount(item))
        val played = Played(adjusted, event)
        return if (store.recordPlay(input.characterId, character, played, clock)) Output.Adjusted else Output.NotFound
    }
}
