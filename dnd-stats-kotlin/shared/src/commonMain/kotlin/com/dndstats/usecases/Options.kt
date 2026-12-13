package com.dndstats.usecases

import com.dndstats.domain.ActionCost
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.DamageType
import com.dndstats.domain.Recharge
import com.dndstats.domain.ScoreName
import com.dndstats.domain.UsesFormula
import com.dndstats.domain.WeaponAbility

enum class ActionCostOption { ACTION, BONUS_ACTION, REACTION, FREE }

enum class UsesOption { FIXED, CHARACTER_LEVEL, ABILITY_MODIFIER }

enum class RechargeOption { SHORT_REST, LONG_REST }

enum class AbilityOption { STRENGTH, DEXTERITY, CONSTITUTION, INTELLIGENCE, WISDOM, CHARISMA }

enum class DamageTypeOption {
    ACID, BLUDGEONING, COLD, FIRE, FORCE, LIGHTNING, NECROTIC, PIERCING, POISON, PSYCHIC, RADIANT, SLASHING, THUNDER,
}

enum class WeaponAbilityOption { STRENGTH, DEXTERITY }

enum class ClassOption { BARBARIAN, BARD, CLERIC, DRUID, FIGHTER, MONK, PALADIN, RANGER, ROGUE, SORCERER, WARLOCK, WIZARD }

internal fun ActionCostOption.toDomain(): ActionCost = ActionCost.valueOf(name)

internal fun ActionCost.toOption(): ActionCostOption = ActionCostOption.valueOf(name)

internal fun UsesOption.toFormula(fixedUses: Int, ability: ScoreName): UsesFormula? = when (this) {
    UsesOption.FIXED -> UsesFormula.Fixed.parse(fixedUses)
    UsesOption.CHARACTER_LEVEL -> UsesFormula.CharacterLevel
    UsesOption.ABILITY_MODIFIER -> UsesFormula.AbilityModifier(ability)
}

internal fun UsesFormula.toOption(): UsesOption = when (this) {
    is UsesFormula.Fixed -> UsesOption.FIXED
    UsesFormula.CharacterLevel -> UsesOption.CHARACTER_LEVEL
    is UsesFormula.AbilityModifier -> UsesOption.ABILITY_MODIFIER
}

internal fun RechargeOption.toDomain(): Recharge = Recharge.valueOf(name)

internal fun Recharge.toOption(): RechargeOption = RechargeOption.valueOf(name)

internal fun AbilityOption.toDomain(): ScoreName = ScoreName.valueOf(name)

internal fun ScoreName.toOption(): AbilityOption = AbilityOption.valueOf(name)

internal fun DamageTypeOption.toDomain(): DamageType = DamageType.valueOf(name)

internal fun DamageType.toOption(): DamageTypeOption = DamageTypeOption.valueOf(name)

internal fun WeaponAbilityOption.toDomain(): WeaponAbility = WeaponAbility.valueOf(name)

internal fun WeaponAbility.toOption(): WeaponAbilityOption = WeaponAbilityOption.valueOf(name)

internal fun ClassOption.toDomain(): CharacterClass = CharacterClass.valueOf(name)

internal fun CharacterClass.toOption(): ClassOption = ClassOption.valueOf(name)
