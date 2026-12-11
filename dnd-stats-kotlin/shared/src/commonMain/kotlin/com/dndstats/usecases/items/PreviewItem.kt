package com.dndstats.usecases.items

import com.dndstats.domain.Validated
import kotlin.uuid.Uuid

class PreviewItem {
    data class Input(val item: ItemInput)

    sealed interface Output {
        data class Preview(val healing: String?, val healingAverage: Int?) : Output

        data class Invalid(val errors: List<ItemInputError>) : Output
    }

    fun execute(input: Input): Output = when (val item = input.item.toItem(Uuid.NIL)) {
        is Validated.Invalid -> Output.Invalid(item.errors)
        is Validated.Valid -> Output.Preview(item.value.healing?.toString(), item.value.healing?.average())
    }
}
