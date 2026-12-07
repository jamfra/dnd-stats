package com.dndstats.usecases

import com.dndstats.domain.PlayEvent
import com.dndstats.domain.startCombat
import kotlin.uuid.Uuid

class StartCombat(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val id: Uuid)

    sealed interface Output {
        data object Started : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output {
        val played = store.play(input.id, clock) { Played(it.startCombat(), PlayEvent.CombatStarted) }
        return if (played) Output.Started else Output.NotFound
    }
}
