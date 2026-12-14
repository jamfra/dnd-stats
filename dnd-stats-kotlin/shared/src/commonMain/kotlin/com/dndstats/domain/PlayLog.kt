package com.dndstats.domain

import kotlin.uuid.Uuid

sealed interface PlayEvent {
    data class Damage(val amount: HitPointAmount) : PlayEvent

    data class Healed(val amount: HitPoints) : PlayEvent

    data class TemporaryHitPointsGained(val amount: HitPointAmount) : PlayEvent

    data class ConditionAdded(val condition: Condition) : PlayEvent

    data class ConditionRemoved(val condition: Condition) : PlayEvent

    data class ExhaustionChanged(val from: ExhaustionLevel, val to: ExhaustionLevel) : PlayEvent

    data class ConcentrationStarted(val concentration: Concentration) : PlayEvent

    data object ConcentrationStopped : PlayEvent

    data class FeatureUsed(val feature: Name) : PlayEvent

    data class FeatureRestored(val feature: Name) : PlayEvent

    data class SlotSpent(val level: SpellLevel) : PlayEvent

    data class SlotRestored(val level: SpellLevel) : PlayEvent

    data class ItemUsed(val item: Name, val healed: HitPoints?) : PlayEvent

    data class ItemCountChanged(val item: Name, val from: Int, val to: Int) : PlayEvent

    data class ShortRested(val hitDice: Int, val healed: HitPoints) : PlayEvent

    data object LongRested : PlayEvent

    data object CombatStarted : PlayEvent

    data class TurnStarted(val round: Int) : PlayEvent

    data object CombatEnded : PlayEvent

    data class Moved(val from: Feet, val to: Feet) : PlayEvent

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

sealed interface Undo {
    data class Undone(val character: Character, val entry: LogEntry) : Undo

    data object NothingToUndo : Undo
}

fun Character.undo(log: List<LogEntry>): Undo {
    val entry = log.undoable(this) ?: return Undo.NothingToUndo
    val snapshot = entry.snapshot ?: return Undo.NothingToUndo
    return Undo.Undone(withPlayState(snapshot), entry)
}
