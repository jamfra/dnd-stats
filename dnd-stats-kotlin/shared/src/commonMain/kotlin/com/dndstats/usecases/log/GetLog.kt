package com.dndstats.usecases.log

import com.dndstats.domain.undoable
import com.dndstats.usecases.CharacterStore
import kotlin.uuid.Uuid

class GetLog(private val store: CharacterStore) {
    data class Input(val id: Uuid)

    data class Line(val id: Uuid, val at: Long, val round: Int?, val event: LogEvent)

    data class Session(val number: Int, val current: Boolean, val endedAt: Long?, val lines: List<Line>)

    sealed interface Output {
        data class Found(val sessions: List<Session>, val undoableEntryId: Uuid?) : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output {
        val character = store.get(input.id) ?: return Output.NotFound
        val entries = store.log(input.id)
        val bySession = entries.groupBy { it.session }
        val sessions = bySession.keys.sortedDescending().map { number ->
            Session(
                number = number,
                current = number == character.playState.session,
                endedAt = bySession[number + 1]?.firstOrNull()?.at?.epochMillis,
                lines = bySession.getValue(number).reversed().map { Line(it.id, it.at.epochMillis, it.round, it.event.toLogEvent()) },
            )
        }
        return Output.Found(sessions, entries.undoable(character)?.id)
    }
}
