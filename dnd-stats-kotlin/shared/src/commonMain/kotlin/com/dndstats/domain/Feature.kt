package com.dndstats.domain

import kotlin.uuid.Uuid

enum class ActionCost(val displayName: String) {
    ACTION("Action"),
    BONUS_ACTION("Bonus action"),
    REACTION("Reaction"),
    FREE("Free");

    companion object {
        fun from(value: String): ActionCost? = entries.firstOrNull {
            it.name.equals(value.trim(), true) || it.displayName.equals(value.trim(), true)
        }
    }
}

enum class Recharge(val displayName: String) {
    SHORT_REST("Short rest"),
    LONG_REST("Long rest");

    companion object {
        fun from(value: String): Recharge? = entries.firstOrNull {
            it.name.equals(value.trim(), true) || it.displayName.equals(value.trim(), true)
        }
    }
}

sealed interface UsesFormula {
    data class Fixed(val uses: Int) : UsesFormula {
        init {
            require(uses in RANGE) { "Fixed uses must be in $RANGE: $uses" }
        }

        companion object {
            val RANGE = 1..20
        }
    }

    data object CharacterLevel : UsesFormula

    data class AbilityModifier(val ability: ScoreName) : UsesFormula
}

data class Feature(
    val id: Uuid,
    val name: String,
    val actionCost: ActionCost,
    val uses: UsesFormula,
    val recharge: Recharge,
) {
    init {
        require(name.isNotBlank() && name == name.trim() && name.length <= MAX_NAME_LENGTH) { "Invalid feature name: $name" }
    }

    fun maxUses(details: CharacterDetails): Int = when (uses) {
        is UsesFormula.Fixed -> uses.uses
        UsesFormula.CharacterLevel -> details.level
        is UsesFormula.AbilityModifier -> details.abilityScores.get(uses.ability).modifier.coerceAtLeast(1)
    }

    companion object {
        const val MAX_NAME_LENGTH = 50
    }
}

enum class UsesKind(val displayName: String) {
    FIXED("Fixed"),
    CHARACTER_LEVEL("Level"),
    ABILITY_MODIFIER("Ability modifier");

    companion object {
        fun from(value: String): UsesKind? = entries.firstOrNull {
            it.name.equals(value.trim(), true) || it.displayName.equals(value.trim(), true)
        }
    }
}
