package com.dndstats.usecases

import com.dndstats.domain.Concentration
import com.dndstats.domain.Validated
import com.dndstats.domain.startConcentrating
import kotlin.uuid.Uuid

class StartConcentrating(private val store: CharacterStore) {
    data class Input(val id: Uuid, val label: String? = null)

    sealed interface Output {
        data object Applied : Output

        data class Invalid(val errors: List<ConditionInputError>) : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = when (val validated = concentration(input.label)) {
        is Validated.Invalid -> Output.Invalid(validated.errors)
        is Validated.Valid -> apply(input.id, validated.value)
    }

    private fun apply(id: Uuid, value: Concentration): Output =
        if (store.change(id) { it.startConcentrating(value) }) Output.Applied else Output.NotFound
}
