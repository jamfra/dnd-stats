package com.dndstats.usecases

import com.dndstats.domain.PlayEvent
import com.dndstats.domain.startTurn
import kotlin.uuid.Uuid

class StartTurn(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val id: Uuid)

    sealed interface Output {
        data object Started : Output

        data object NotInCombat : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        val next = character.startTurn() ?: return Output.NotInCombat
        val event = PlayEvent.TurnStarted(next.playState.combat?.round ?: 1)
        return if (store.recordPlay(input.id, character, Played(next, event), clock)) Output.Started else Output.NotFound
    }
}
