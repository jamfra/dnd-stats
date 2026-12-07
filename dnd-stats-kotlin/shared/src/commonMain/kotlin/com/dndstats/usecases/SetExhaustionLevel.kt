package com.dndstats.usecases

import com.dndstats.domain.ExhaustionLevel
import com.dndstats.domain.Validated
import com.dndstats.domain.withExhaustion
import kotlin.uuid.Uuid

class SetExhaustionLevel(private val store: CharacterStore) {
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

    private fun apply(id: Uuid, value: ExhaustionLevel): Output =
        if (store.change(id) { it.withExhaustion(value) }) Output.Applied else Output.NotFound
}
