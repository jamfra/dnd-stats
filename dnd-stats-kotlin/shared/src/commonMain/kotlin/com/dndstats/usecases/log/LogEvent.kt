package com.dndstats.usecases.log

import com.dndstats.domain.PlayEvent
import com.dndstats.usecases.combat.Slot
import com.dndstats.usecases.combat.toSlot

sealed interface LogEvent {
    data class Damage(val amount: Int) : LogEvent

    data class Healed(val amount: Int) : LogEvent

    data class TemporaryHitPointsGained(val amount: Int) : LogEvent

    data class ConditionAdded(val condition: String) : LogEvent

    data class ConditionRemoved(val condition: String) : LogEvent

    data class ExhaustionChanged(val from: Int, val to: Int) : LogEvent

    data class ConcentrationStarted(val label: String?) : LogEvent

    data object ConcentrationStopped : LogEvent

    data class FeatureUsed(val feature: String) : LogEvent

    data class FeatureRestored(val feature: String) : LogEvent

    data class SlotSpent(val level: Int) : LogEvent

    data class SlotRestored(val level: Int) : LogEvent

    data class ItemUsed(val item: String, val healed: Int?) : LogEvent

    data class ItemCountChanged(val item: String, val from: Int, val to: Int) : LogEvent

    data class ShortRested(val hitDice: Int, val healed: Int) : LogEvent

    data object LongRested : LogEvent

    data object CombatStarted : LogEvent

    data class TurnStarted(val round: Int) : LogEvent

    data object CombatEnded : LogEvent

    data class Moved(val from: Int, val to: Int) : LogEvent

    data class TurnSlotChanged(val slot: Slot, val used: Boolean) : LogEvent
}

internal fun PlayEvent.toLogEvent(): LogEvent = when (this) {
    is PlayEvent.Damage -> LogEvent.Damage(amount)
    is PlayEvent.Healed -> LogEvent.Healed(amount)
    is PlayEvent.TemporaryHitPointsGained -> LogEvent.TemporaryHitPointsGained(amount)
    is PlayEvent.ConditionAdded -> LogEvent.ConditionAdded(condition)
    is PlayEvent.ConditionRemoved -> LogEvent.ConditionRemoved(condition)
    is PlayEvent.ExhaustionChanged -> LogEvent.ExhaustionChanged(from, to)
    is PlayEvent.ConcentrationStarted -> LogEvent.ConcentrationStarted(label)
    PlayEvent.ConcentrationStopped -> LogEvent.ConcentrationStopped
    is PlayEvent.FeatureUsed -> LogEvent.FeatureUsed(feature)
    is PlayEvent.FeatureRestored -> LogEvent.FeatureRestored(feature)
    is PlayEvent.SlotSpent -> LogEvent.SlotSpent(level)
    is PlayEvent.SlotRestored -> LogEvent.SlotRestored(level)
    is PlayEvent.ItemUsed -> LogEvent.ItemUsed(item, healed)
    is PlayEvent.ItemCountChanged -> LogEvent.ItemCountChanged(item, from, to)
    is PlayEvent.ShortRested -> LogEvent.ShortRested(hitDice, healed)
    PlayEvent.LongRested -> LogEvent.LongRested
    PlayEvent.CombatStarted -> LogEvent.CombatStarted
    is PlayEvent.TurnStarted -> LogEvent.TurnStarted(round)
    PlayEvent.CombatEnded -> LogEvent.CombatEnded
    is PlayEvent.Moved -> LogEvent.Moved(from, to)
    is PlayEvent.TurnSlotChanged -> LogEvent.TurnSlotChanged(slot.toSlot(), used)
}
