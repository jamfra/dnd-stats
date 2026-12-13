package com.dndstats.android.ui

import com.dndstats.usecases.combat.Slot
import com.dndstats.usecases.log.LogEvent

private val ORDINALS = listOf("1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "8th", "9th")

private fun slot(level: Int) = ORDINALS.getOrElse(level - 1) { "${level}th" }

private fun hitDice(count: Int) = if (count == 1) "1 hit die" else "$count hit dice"

private fun slotName(slot: Slot) = when (slot) {
    Slot.ACTION -> "action"
    Slot.BONUS_ACTION -> "bonus action"
    Slot.REACTION -> "reaction"
}

private fun concentrating(label: String?) = label?.let { "Concentrating on $it" } ?: "Concentrating"

private fun itemUsed(item: String, healed: Int?) = healed?.let { "Used $item · healed $it" } ?: "Used $item"

private fun turnSlot(slot: Slot, used: Boolean) = "${if (used) "Used" else "Cleared"} ${slotName(slot)}"

fun LogEvent.text(): String = when (this) {
    is LogEvent.Damage -> "Took $amount damage"
    is LogEvent.Healed -> "Healed $amount"
    is LogEvent.TemporaryHitPointsGained -> "Gained $amount temp HP"
    is LogEvent.ConditionAdded -> condition
    is LogEvent.ConditionRemoved -> "No longer $condition"
    is LogEvent.ExhaustionChanged -> "Exhaustion $from → $to"
    is LogEvent.ConcentrationStarted -> concentrating(label)
    LogEvent.ConcentrationStopped -> "Stopped concentrating"
    is LogEvent.FeatureUsed -> "Used $feature"
    is LogEvent.FeatureRestored -> "Restored a use of $feature"
    is LogEvent.SlotSpent -> "Spent a ${slot(level)}-level slot"
    is LogEvent.SlotRestored -> "Restored a ${slot(level)}-level slot"
    is LogEvent.ItemUsed -> itemUsed(item, healed)
    is LogEvent.ItemCountChanged -> "$item ×$from → ×$to"
    is LogEvent.ShortRested -> "Short rest · ${hitDice(hitDice)}, healed $healed"
    LogEvent.LongRested -> "Long rest"
    LogEvent.CombatStarted -> "Combat started"
    is LogEvent.TurnStarted -> "Round $round"
    LogEvent.CombatEnded -> "Combat ended"
    is LogEvent.Moved -> "Moved $from → $to ft"
    is LogEvent.TurnSlotChanged -> turnSlot(slot, used)
}
