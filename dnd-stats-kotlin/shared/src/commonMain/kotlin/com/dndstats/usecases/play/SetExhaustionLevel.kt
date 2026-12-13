package com.dndstats.usecases.play

import com.dndstats.domain.ExhaustionLevel
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Validated
import com.dndstats.domain.withExhaustion
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.Clock
import com.dndstats.usecases.Played
import com.dndstats.usecases.play
import com.dndstats.usecases.systemClock
import kotlin.uuid.Uuid

class SetExhaustionLevel(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val id: Uuid, val level: Int)

    sealed interface Output {
        data object Applied : Output

        data class Invalid(val errors: List<ConditionInputError>) : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = when (val validated = exhaustionLevel(input.level)) {
        is Validated.Invalid -> Output.Invalid(validated.errors)
        is Validated.Valid -> apply(input.id, validated.value)
    }

    private fun apply(id: Uuid, value: ExhaustionLevel): Output {
        val played = store.play(id, clock) { character ->
            Played(character.withExhaustion(value), PlayEvent.ExhaustionChanged(character.playState.exhaustionLevel.value, value.value))
        }
        return if (played) Output.Applied else Output.NotFound
    }
}
