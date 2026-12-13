package com.dndstats.domain

import kotlin.uuid.Uuid

enum class ActionCost { ACTION, BONUS_ACTION, REACTION, FREE }

enum class Recharge { SHORT_REST, LONG_REST }

sealed interface UsesFormula {
    data class Fixed(val uses: Int) : UsesFormula {
        init {
            require(uses in RANGE) { "Fixed uses must be in $RANGE: $uses" }
        }

        companion object {
            val RANGE = 1..20

            fun parse(uses: Int): Fixed? = if (uses in RANGE) Fixed(uses) else null
        }
    }

    data object CharacterLevel : UsesFormula

    data class AbilityModifier(val ability: ScoreName) : UsesFormula
}

data class Feature(
    val id: Uuid,
    val name: Name,
    val actionCost: ActionCost,
    val uses: UsesFormula,
    val recharge: Recharge,
) {
    fun maxUses(details: CharacterDetails): Int = when (uses) {
        is UsesFormula.Fixed -> uses.uses
        UsesFormula.CharacterLevel -> details.level.value
        is UsesFormula.AbilityModifier -> details.abilityScores.get(uses.ability).modifier.coerceAtLeast(1)
    }
}
