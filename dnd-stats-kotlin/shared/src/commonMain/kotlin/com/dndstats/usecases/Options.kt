package com.dndstats.usecases

import com.dndstats.domain.ActionCost
import com.dndstats.domain.Recharge
import com.dndstats.domain.ScoreName
import com.dndstats.domain.UsesKind

enum class ActionCostOption { ACTION, BONUS_ACTION, REACTION, FREE }

enum class UsesOption { FIXED, CHARACTER_LEVEL, ABILITY_MODIFIER }

enum class RechargeOption { SHORT_REST, LONG_REST }

enum class AbilityOption { STRENGTH, DEXTERITY, CONSTITUTION, INTELLIGENCE, WISDOM, CHARISMA }

internal fun ActionCostOption.toDomain(): ActionCost = ActionCost.valueOf(name)

internal fun ActionCost.toOption(): ActionCostOption = ActionCostOption.valueOf(name)

internal fun UsesOption.toDomain(): UsesKind = UsesKind.valueOf(name)

internal fun UsesKind.toOption(): UsesOption = UsesOption.valueOf(name)

internal fun RechargeOption.toDomain(): Recharge = Recharge.valueOf(name)

internal fun Recharge.toOption(): RechargeOption = RechargeOption.valueOf(name)

internal fun AbilityOption.toDomain(): ScoreName = ScoreName.valueOf(name)

internal fun ScoreName.toOption(): AbilityOption = AbilityOption.valueOf(name)
