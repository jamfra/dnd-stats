package com.dndstats.domain

import kotlin.uuid.Uuid

sealed interface PlayEvent {
    data class Damage(val amount: Int) : PlayEvent

    data class Healed(val amount: Int) : PlayEvent

    data class TemporaryHitPointsGained(val amount: Int) : PlayEvent

    data class ConditionAdded(val condition: String) : PlayEvent

    data class ConditionRemoved(val condition: String) : PlayEvent

    data class ExhaustionChanged(val from: Int, val to: Int) : PlayEvent

    data class ConcentrationStarted(val label: String?) : PlayEvent

    data object ConcentrationStopped : PlayEvent

    data class FeatureUsed(val feature: String) : PlayEvent

    data class FeatureRestored(val feature: String) : PlayEvent

    data class SlotSpent(val level: Int) : PlayEvent

    data class SlotRestored(val level: Int) : PlayEvent

    data class ItemUsed(val item: String, val healed: Int?) : PlayEvent

    data class ItemCountChanged(val item: String, val from: Int, val to: Int) : PlayEvent

    data class ShortRested(val hitDice: Int, val healed: Int) : PlayEvent

    data object LongRested : PlayEvent

    data object CombatStarted : PlayEvent

    data class TurnStarted(val round: Int) : PlayEvent

    data object CombatEnded : PlayEvent

    data class Moved(val from: Int, val to: Int) : PlayEvent

    data class TurnSlotChanged(val slot: TurnSlot, val used: Boolean) : PlayEvent
}

data class LogEntry(
    val id: Uuid,
    val at: Timestamp,
    val round: Int?,
    val event: PlayEvent,
    val snapshot: PlayState?,
    val session: Int,
    val buildVersion: Int,
)

fun LogEntry.sealsEntryAt(session: Int, buildVersion: Int): Boolean =
    session < this.session || buildVersion < this.buildVersion

fun LogEntry.isSealedBy(next: LogEntry): Boolean = next.sealsEntryAt(session, buildVersion)

fun List<LogEntry>.undoable(character: Character): LogEntry? = lastOrNull()?.takeIf {
    it.snapshot != null && it.session == character.playState.session && it.buildVersion == character.buildVersion
}
