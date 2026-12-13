package com.dndstats.usecases.log

import com.dndstats.domain.Undo
import com.dndstats.domain.undo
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
        return when (val undo = character.undo(store.log(input.id))) {
            Undo.NothingToUndo -> Output.NothingToUndo
            is Undo.Undone -> restore(input.id, undo)
        }
    }

    private fun restore(id: Uuid, undo: Undo.Undone): Output {
        val restored = store.undo(id, undo.character, undo.entry.id)
        return if (restored) Output.Undone(undo.entry.event.toLogEvent()) else Output.NotFound
    }
}
