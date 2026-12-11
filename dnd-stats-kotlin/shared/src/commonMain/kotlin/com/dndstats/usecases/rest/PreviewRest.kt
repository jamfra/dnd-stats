package com.dndstats.usecases.rest

import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class PreviewRest(private val store: CharacterStore) {
    data class Input(val id: Uuid, val kind: RestKind, val hitDieRolls: List<Int> = emptyList())

    sealed interface Output {
        data class Preview(val summary: RestOutcome) : Output

        data class Invalid(val errors: List<RestInputError>) : Output

        data object NoHitDiceLeft : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        return when (val attempt = character.rest(input.kind, input.hitDieRolls)) {
            is RestAttempt.Invalid -> Output.Invalid(attempt.errors)
            RestAttempt.NoHitDiceLeft -> Output.NoHitDiceLeft
            is RestAttempt.Done -> Output.Preview(attempt.rest.summary.toOutcome())
        }
    }
}
