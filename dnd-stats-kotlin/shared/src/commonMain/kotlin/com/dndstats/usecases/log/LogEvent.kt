package com.dndstats.usecases.log

import com.dndstats.domain.PlayEvent
import com.dndstats.usecases.combat.Slot
import com.dndstats.usecases.combat.toSlot
import com.dndstats.usecases.play.label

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
    is PlayEvent.Damage -> LogEvent.Damage(amount.value)
    is PlayEvent.Healed -> LogEvent.Healed(amount.value)
    is PlayEvent.TemporaryHitPointsGained -> LogEvent.TemporaryHitPointsGained(amount.value)
    is PlayEvent.ConditionAdded -> LogEvent.ConditionAdded(condition.label)
    is PlayEvent.ConditionRemoved -> LogEvent.ConditionRemoved(condition.label)
    is PlayEvent.ExhaustionChanged -> LogEvent.ExhaustionChanged(from.value, to.value)
    is PlayEvent.ConcentrationStarted -> LogEvent.ConcentrationStarted(concentration.label)
    PlayEvent.ConcentrationStopped -> LogEvent.ConcentrationStopped
    is PlayEvent.FeatureUsed -> LogEvent.FeatureUsed(feature.value)
    is PlayEvent.FeatureRestored -> LogEvent.FeatureRestored(feature.value)
    is PlayEvent.SlotSpent -> LogEvent.SlotSpent(level.value)
    is PlayEvent.SlotRestored -> LogEvent.SlotRestored(level.value)
    is PlayEvent.ItemUsed -> LogEvent.ItemUsed(item.value, healed?.value)
    is PlayEvent.ItemCountChanged -> LogEvent.ItemCountChanged(item.value, from, to)
    is PlayEvent.ShortRested -> LogEvent.ShortRested(hitDice, healed.value)
    PlayEvent.LongRested -> LogEvent.LongRested
    PlayEvent.CombatStarted -> LogEvent.CombatStarted
    is PlayEvent.TurnStarted -> LogEvent.TurnStarted(round)
    PlayEvent.CombatEnded -> LogEvent.CombatEnded
    is PlayEvent.Moved -> LogEvent.Moved(from.value, to.value)
    is PlayEvent.TurnSlotChanged -> LogEvent.TurnSlotChanged(slot.toSlot(), used)
}
