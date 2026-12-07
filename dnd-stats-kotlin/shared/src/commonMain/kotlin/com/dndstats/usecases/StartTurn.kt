package com.dndstats.usecases

import com.dndstats.domain.startTurn
import kotlin.uuid.Uuid

class StartTurn(private val store: CharacterStore) {
    data class Input(val id: Uuid)

    sealed interface Output {
        data object Started : Output

        data object NotInCombat : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        val next = character.startTurn() ?: return Output.NotInCombat
        return if (store.update(input.id, next)) Output.Started else Output.NotFound
    }
}
