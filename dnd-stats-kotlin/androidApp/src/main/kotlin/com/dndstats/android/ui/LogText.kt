package com.dndstats.android.ui

import com.dndstats.usecases.combat.Slot
import com.dndstats.usecases.log.LogEvent
import com.dndstats.usecases.log.LogEventKind

private val ORDINALS = listOf("1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "8th", "9th")

private fun slot(level: Int?) = ORDINALS.getOrElse((level ?: 1) - 1) { "${level}th" }

private fun hitDice(count: Int?) = if (count == 1) "1 hit die" else "$count hit dice"

private fun slotName(slot: Slot?) = when (slot) {
    Slot.ACTION, null -> "action"
    Slot.BONUS_ACTION -> "bonus action"
    Slot.REACTION -> "reaction"
}

private val FORMATS: Map<LogEventKind, (LogEvent) -> String> = mapOf(
    LogEventKind.DAMAGE to { e -> "Took ${e.amount} damage" },
    LogEventKind.HEALED to { e -> "Healed ${e.amount}" },
    LogEventKind.TEMPORARY_HIT_POINTS to { e -> "Gained ${e.amount} temp HP" },
    LogEventKind.CONDITION_ADDED to { e -> "${e.name}" },
    LogEventKind.CONDITION_REMOVED to { e -> "No longer ${e.name}" },
    LogEventKind.EXHAUSTION_CHANGED to { e -> "Exhaustion ${e.from} → ${e.to}" },
    LogEventKind.CONCENTRATION_STARTED to { e -> e.name?.let { "Concentrating on $it" } ?: "Concentrating" },
    LogEventKind.CONCENTRATION_STOPPED to { _ -> "Stopped concentrating" },
    LogEventKind.FEATURE_USED to { e -> "Used ${e.name}" },
    LogEventKind.FEATURE_RESTORED to { e -> "Restored a use of ${e.name}" },
    LogEventKind.SLOT_SPENT to { e -> "Spent a ${slot(e.amount)}-level slot" },
    LogEventKind.SLOT_RESTORED to { e -> "Restored a ${slot(e.amount)}-level slot" },
    LogEventKind.ITEM_USED to { e -> e.amount?.let { "Used ${e.name} · healed $it" } ?: "Used ${e.name}" },
    LogEventKind.ITEM_COUNT_CHANGED to { e -> "${e.name} ×${e.from} → ×${e.to}" },
    LogEventKind.SHORT_REST to { e -> "Short rest · ${hitDice(e.from)}, healed ${e.amount}" },
    LogEventKind.LONG_REST to { _ -> "Long rest" },
    LogEventKind.COMBAT_STARTED to { _ -> "Combat started" },
    LogEventKind.TURN_STARTED to { e -> "Round ${e.amount}" },
    LogEventKind.COMBAT_ENDED to { _ -> "Combat ended" },
    LogEventKind.MOVED to { e -> "Moved ${e.from} → ${e.to} ft" },
    LogEventKind.TURN_SLOT_USED to { e -> "Used ${slotName(e.slot)}" },
    LogEventKind.TURN_SLOT_CLEARED to { e -> "Cleared ${slotName(e.slot)}" },
)

fun LogEvent.text(): String = FORMATS.getValue(kind)(this)
