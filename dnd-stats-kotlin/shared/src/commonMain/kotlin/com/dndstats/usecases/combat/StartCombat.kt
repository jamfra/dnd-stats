package com.dndstats.usecases.combat

import com.dndstats.domain.PlayEvent
import com.dndstats.domain.startCombat
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.Clock
import com.dndstats.usecases.Played
import com.dndstats.usecases.play
import com.dndstats.usecases.systemClock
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
