package com.dndstats.usecases

import com.dndstats.domain.Condition
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Validated
import com.dndstats.domain.removeCondition
import kotlin.uuid.Uuid

class RemoveCondition(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val id: Uuid, val condition: String)

    sealed interface Output {
        data object Applied : Output

        data class Invalid(val errors: List<ConditionInputError>) : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = when (val validated = condition(input.condition)) {
        is Validated.Invalid -> Output.Invalid(validated.errors)
        is Validated.Valid -> apply(input.id, validated.value)
    }

    private fun apply(id: Uuid, value: Condition): Output {
        val played = store.play(id, clock) { character ->
            Played(character.removeCondition(value), PlayEvent.ConditionRemoved(value.displayName))
        }
        return if (played) Output.Applied else Output.NotFound
    }
}
