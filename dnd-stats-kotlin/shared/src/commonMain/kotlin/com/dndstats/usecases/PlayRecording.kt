package com.dndstats.usecases

import com.dndstats.domain.Character
import com.dndstats.domain.LogEntry
import com.dndstats.domain.Timestamp
import kotlin.uuid.Uuid

internal fun CharacterStore.recordPlay(id: Uuid, before: Character, played: Played, clock: Clock): Boolean {
    val after = played.character
    if (after.playState == before.playState) return true
    val entry = LogEntry(
        id = Uuid.random(),
        at = Timestamp(clock.now()),
        round = after.playState.combat?.round,
        event = played.event,
        snapshot = before.playState,
        session = after.playState.session,
        buildVersion = after.buildVersion,
    )
    return record(id, after, entry)
}

internal fun CharacterStore.play(id: Uuid, clock: Clock, change: (Character) -> Played): Boolean = atomically {
    val before = get(id)
    before != null && recordPlay(id, before, change(before), clock)
}
