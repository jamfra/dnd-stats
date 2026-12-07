package com.dndstats.usecases

import com.dndstats.domain.endCombat
import kotlin.uuid.Uuid

class EndCombat(private val store: CharacterStore) {
    data class Input(val id: Uuid)

    sealed interface Output {
        data object Ended : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = if (store.change(input.id) { it.endCombat() }) Output.Ended else Output.NotFound
}
