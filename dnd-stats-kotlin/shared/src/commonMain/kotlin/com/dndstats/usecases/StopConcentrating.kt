package com.dndstats.usecases

import com.dndstats.domain.stopConcentrating
import kotlin.uuid.Uuid

class StopConcentrating(private val store: CharacterStore) {
    data class Input(val id: Uuid)

    sealed interface Output {
        data object Applied : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output =
        if (store.change(input.id) { it.stopConcentrating() }) Output.Applied else Output.NotFound
}
