package com.dndstats.usecases

import kotlin.uuid.Uuid

class ShortRest(private val store: CharacterStore) {
    data class Input(val id: Uuid, val hitDieRolls: List<Int> = emptyList())

    sealed interface Output {
        data class Rested(val summary: RestOutcome) : Output

        data class Invalid(val errors: List<RestInputError>) : Output

        data object NoHitDiceLeft : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        return when (val attempt = character.rest(RestKind.SHORT, input.hitDieRolls)) {
            is RestAttempt.Invalid -> Output.Invalid(attempt.errors)
            RestAttempt.NoHitDiceLeft -> Output.NoHitDiceLeft
            is RestAttempt.Done -> save(input.id, attempt)
        }
    }

    private fun save(id: Uuid, attempt: RestAttempt.Done): Output =
        if (store.update(id, attempt.rest.character)) Output.Rested(attempt.rest.summary.toOutcome()) else Output.NotFound
}
