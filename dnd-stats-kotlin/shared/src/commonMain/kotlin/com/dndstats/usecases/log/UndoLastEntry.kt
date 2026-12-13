package com.dndstats.usecases.log

import com.dndstats.domain.undoable
import com.dndstats.domain.withPlayState
import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class UndoLastEntry(private val store: CharacterStore) {
    data class Input(val id: Uuid)

    sealed interface Output {
        data class Undone(val event: LogEvent) : Output

        data object NothingToUndo : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        val entry = store.log(input.id).undoable(character) ?: return Output.NothingToUndo
        val restored = character.withPlayState(checkNotNull(entry.snapshot))
        return if (store.undo(input.id, restored, entry.id)) Output.Undone(entry.event.toLogEvent()) else Output.NotFound
    }
}
