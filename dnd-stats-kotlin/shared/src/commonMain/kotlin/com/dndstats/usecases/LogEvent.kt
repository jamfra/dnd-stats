package com.dndstats.usecases

import com.dndstats.domain.PlayEvent

enum class LogEventKind {
    DAMAGE,
    HEALED,
    TEMPORARY_HIT_POINTS,
    CONDITION_ADDED,
    CONDITION_REMOVED,
    EXHAUSTION_CHANGED,
    CONCENTRATION_STARTED,
    CONCENTRATION_STOPPED,
    FEATURE_USED,
    FEATURE_RESTORED,
    SLOT_SPENT,
    SLOT_RESTORED,
    ITEM_USED,
    ITEM_COUNT_CHANGED,
    SHORT_REST,
    LONG_REST,
    COMBAT_STARTED,
    TURN_STARTED,
    COMBAT_ENDED,
    MOVED,
    TURN_SLOT_USED,
    TURN_SLOT_CLEARED,
}

data class LogEvent(
    val kind: LogEventKind,
    val name: String? = null,
    val amount: Int? = null,
    val from: Int? = null,
    val to: Int? = null,
    val slot: Slot? = null,
)

internal fun PlayEvent.toLogEvent(): LogEvent = healthEvent() ?: resourceEvent() ?: flowEvent()

private fun PlayEvent.healthEvent(): LogEvent? = when (this) {
    is PlayEvent.Damage -> LogEvent(LogEventKind.DAMAGE, amount = amount)
    is PlayEvent.Healed -> LogEvent(LogEventKind.HEALED, amount = amount)
    is PlayEvent.TemporaryHitPointsGained -> LogEvent(LogEventKind.TEMPORARY_HIT_POINTS, amount = amount)
    is PlayEvent.ConditionAdded -> LogEvent(LogEventKind.CONDITION_ADDED, name = condition)
    is PlayEvent.ConditionRemoved -> LogEvent(LogEventKind.CONDITION_REMOVED, name = condition)
    is PlayEvent.ExhaustionChanged -> LogEvent(LogEventKind.EXHAUSTION_CHANGED, from = from, to = to)
    is PlayEvent.ConcentrationStarted -> LogEvent(LogEventKind.CONCENTRATION_STARTED, name = label)
    PlayEvent.ConcentrationStopped -> LogEvent(LogEventKind.CONCENTRATION_STOPPED)
    else -> null
}

private fun PlayEvent.resourceEvent(): LogEvent? = when (this) {
    is PlayEvent.FeatureUsed -> LogEvent(LogEventKind.FEATURE_USED, name = feature)
    is PlayEvent.FeatureRestored -> LogEvent(LogEventKind.FEATURE_RESTORED, name = feature)
    is PlayEvent.SlotSpent -> LogEvent(LogEventKind.SLOT_SPENT, amount = level)
    is PlayEvent.SlotRestored -> LogEvent(LogEventKind.SLOT_RESTORED, amount = level)
    is PlayEvent.ItemUsed -> LogEvent(LogEventKind.ITEM_USED, name = item, amount = healed)
    is PlayEvent.ItemCountChanged -> LogEvent(LogEventKind.ITEM_COUNT_CHANGED, name = item, from = from, to = to)
    else -> null
}

private fun PlayEvent.flowEvent(): LogEvent = when (this) {
    is PlayEvent.ShortRested -> LogEvent(LogEventKind.SHORT_REST, amount = healed, from = hitDice)
    PlayEvent.LongRested -> LogEvent(LogEventKind.LONG_REST)
    PlayEvent.CombatStarted -> LogEvent(LogEventKind.COMBAT_STARTED)
    is PlayEvent.TurnStarted -> LogEvent(LogEventKind.TURN_STARTED, amount = round)
    PlayEvent.CombatEnded -> LogEvent(LogEventKind.COMBAT_ENDED)
    is PlayEvent.Moved -> LogEvent(LogEventKind.MOVED, from = from, to = to)
    is PlayEvent.TurnSlotChanged ->
        LogEvent(if (used) LogEventKind.TURN_SLOT_USED else LogEventKind.TURN_SLOT_CLEARED, slot = slot.toSlot())
    else -> error("Unmapped play event $this")
}
