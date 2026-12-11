package com.dndstats.usecases.rest

import com.dndstats.domain.PlayEvent
import com.dndstats.domain.longRest
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.Clock
import com.dndstats.usecases.Played
import com.dndstats.usecases.recordPlay
import com.dndstats.usecases.systemClock
import kotlin.uuid.Uuid

class LongRest(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val id: Uuid)

    sealed interface Output {
        data class Rested(val summary: RestOutcome) : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        val rest = character.longRest()
        val played = Played(rest.character, PlayEvent.LongRested)
        return if (store.recordPlay(input.id, character, played, clock)) Output.Rested(rest.summary.toOutcome()) else Output.NotFound
    }
}
