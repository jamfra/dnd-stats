package com.dndstats.usecases.play

import com.dndstats.domain.PlayState

data class ActiveConditions(
    val conditions: List<String> = emptyList(),
    val exhaustionLevel: Int = 0,
    val concentrating: Boolean = false,
    val concentrationLabel: String? = null,
) {
    val labels: List<String>
        get() = buildList {
            addAll(conditions)
            if (exhaustionLevel > 0) add("Exhaustion $exhaustionLevel")
            if (concentrating) add(concentrationLabel?.let { "Concentrating: $it" } ?: "Concentrating")
        }
}

internal fun PlayState.activeConditions() = ActiveConditions(
    conditions = conditions.sortedBy { it.ordinal }.map { it.displayName },
    exhaustionLevel = exhaustionLevel.value,
    concentrating = concentration != null,
    concentrationLabel = concentration?.label,
)
