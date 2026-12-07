package com.dndstats.usecases

import com.dndstats.domain.startCombat
import kotlin.uuid.Uuid

class StartCombat(private val store: CharacterStore) {
    data class Input(val id: Uuid)

    sealed interface Output {
        data object Started : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = if (store.change(input.id) { it.startCombat() }) Output.Started else Output.NotFound
}
