package com.dndstats.usecases

import com.dndstats.domain.Condition
import com.dndstats.domain.Validated
import com.dndstats.domain.removeCondition
import kotlin.uuid.Uuid

class RemoveCondition(private val store: CharacterStore) {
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

    private fun apply(id: Uuid, value: Condition): Output =
        if (store.change(id) { it.removeCondition(value) }) Output.Applied else Output.NotFound
}
