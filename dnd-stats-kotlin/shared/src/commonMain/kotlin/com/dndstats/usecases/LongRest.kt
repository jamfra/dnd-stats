package com.dndstats.usecases

import com.dndstats.domain.longRest
import kotlin.uuid.Uuid

class LongRest(private val store: CharacterStore) {
    data class Input(val id: Uuid)

    sealed interface Output {
        data class Rested(val summary: RestOutcome) : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        val rest = character.longRest()
        return if (store.update(input.id, rest.character)) Output.Rested(rest.summary.toOutcome()) else Output.NotFound
    }
}
