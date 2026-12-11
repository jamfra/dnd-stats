package com.dndstats.usecases.rest

import com.dndstats.domain.Character
import com.dndstats.domain.PlayEvent
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.Clock
import com.dndstats.usecases.Played
import com.dndstats.usecases.recordPlay
import com.dndstats.usecases.systemClock
import kotlin.uuid.Uuid

class ShortRest(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val id: Uuid, val hitDieRolls: List<Int> = emptyList())

    sealed interface Output {
        data class Rested(val summary: RestOutcome) : Output

        data class Invalid(val errors: List<RestInputError>) : Output

        data object NoHitDiceLeft : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        return when (val attempt = character.rest(RestKind.SHORT, input.hitDieRolls)) {
            is RestAttempt.Invalid -> Output.Invalid(attempt.errors)
            RestAttempt.NoHitDiceLeft -> Output.NoHitDiceLeft
            is RestAttempt.Done -> save(input.id, character, attempt)
        }
    }

    private fun save(id: Uuid, before: Character, attempt: RestAttempt.Done): Output {
        val summary = attempt.rest.summary
        val event = PlayEvent.ShortRested(summary.hitDiceSpent, summary.hitPointsAfter - summary.hitPointsBefore)
        val recorded = store.recordPlay(id, before, Played(attempt.rest.character, event), clock)
        return if (recorded) Output.Rested(summary.toOutcome()) else Output.NotFound
    }
}
