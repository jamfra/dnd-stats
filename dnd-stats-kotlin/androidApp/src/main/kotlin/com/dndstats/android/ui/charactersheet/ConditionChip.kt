package com.dndstats.android.ui.charactersheet

import com.dndstats.usecases.ActiveConditions

sealed interface ConditionChip {
    val label: String

    data class Condition(val name: String) : ConditionChip {
        override val label: String get() = name
    }

    data class Exhaustion(val level: Int) : ConditionChip {
        override val label: String get() = "Exhaustion $level"
    }

    data class Concentration(val spell: String?) : ConditionChip {
        override val label: String get() = spell?.let { "Concentrating: $it" } ?: "Concentrating"
    }
}

fun ActiveConditions.chips(): List<ConditionChip> = buildList {
    conditions.forEach { add(ConditionChip.Condition(it)) }
    if (exhaustionLevel > 0) add(ConditionChip.Exhaustion(exhaustionLevel))
    if (concentrating) add(ConditionChip.Concentration(concentrationLabel))
}

data class ConditionsUiState(
    val removed: ConditionChip? = null,
    val addSheetOpen: Boolean = false,
    val error: String? = null,
)

interface ConditionActions {
    fun openAddSheet()
    fun closeAddSheet()
    fun add(condition: String)
    fun startExhaustion()
    fun setExhaustion(level: Int)
    fun startConcentrating(label: String)
    fun remove(chip: ConditionChip)
    fun undo(chip: ConditionChip)
    fun clearUndo()
}
