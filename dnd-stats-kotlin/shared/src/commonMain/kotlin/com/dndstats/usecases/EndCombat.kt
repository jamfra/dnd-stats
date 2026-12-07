package com.dndstats.usecases

import com.dndstats.domain.PlayEvent
import com.dndstats.domain.endCombat
import kotlin.uuid.Uuid

class EndCombat(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val id: Uuid)

    sealed interface Output {
        data object Ended : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output {
        val played = store.play(input.id, clock) { Played(it.endCombat(), PlayEvent.CombatEnded) }
        return if (played) Output.Ended else Output.NotFound
    }
}
