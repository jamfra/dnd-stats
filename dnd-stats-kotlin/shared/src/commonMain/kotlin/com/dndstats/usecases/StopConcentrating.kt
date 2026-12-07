package com.dndstats.usecases

import com.dndstats.domain.PlayEvent
import com.dndstats.domain.stopConcentrating
import kotlin.uuid.Uuid

class StopConcentrating(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val id: Uuid)

    sealed interface Output {
        data object Applied : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output {
        val played = store.play(input.id, clock) { Played(it.stopConcentrating(), PlayEvent.ConcentrationStopped) }
        return if (played) Output.Applied else Output.NotFound
    }
}
