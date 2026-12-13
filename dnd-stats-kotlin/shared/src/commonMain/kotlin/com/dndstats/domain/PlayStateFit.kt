package com.dndstats.domain

internal fun PlayState.fittedTo(details: CharacterDetails, features: List<Feature>, items: List<Item>): PlayState = copy(
    damageTaken = damageTaken.coerceAtMost(maxHitPoints(details)),
    spentUses = features.mapNotNull { feature ->
        val spent = minOf(spent(feature.id), feature.maxUses(details))
        if (spent > 0) feature.id to spent else null
    }.toMap(),
    combat = combat?.let { it.copy(feetMoved = it.feetMoved.coerceAtMost(details.speed)) },
    spentSlots = maxSlots(details).let { max ->
        spentSlots.mapNotNull { (level, spent) ->
            val fitted = minOf(spent, max[level] ?: 0)
            if (fitted > 0) level to fitted else null
        }.toMap()
    },
    spentHitDice = spentHitDice.coerceAtMost(details.level.value),
    itemCounts = itemCounts.filterKeys { id -> items.any { it.id == id } },
)
