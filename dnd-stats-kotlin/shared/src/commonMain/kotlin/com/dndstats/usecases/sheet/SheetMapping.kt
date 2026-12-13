package com.dndstats.usecases.sheet

import com.dndstats.domain.Attack
import com.dndstats.domain.Character
import com.dndstats.domain.Feature
import com.dndstats.domain.Item
import com.dndstats.domain.ScoreName
import com.dndstats.domain.Spellcasting
import com.dndstats.domain.UsesFormula
import com.dndstats.domain.attackWith
import com.dndstats.domain.currentHitPoints
import com.dndstats.domain.hitDie
import com.dndstats.domain.itemCount
import com.dndstats.domain.maxUses
import com.dndstats.domain.remainingHitDice
import com.dndstats.domain.remainingUses
import com.dndstats.domain.spellcasting
import com.dndstats.domain.temporaryHitPoints
import com.dndstats.usecases.AbilityOption
import com.dndstats.usecases.RechargeOption
import com.dndstats.usecases.UsesOption
import com.dndstats.usecases.combat.toState
import com.dndstats.usecases.play.activeConditions
import com.dndstats.usecases.toOption

internal fun Character.toSheet(): CharacterSheet {
    val info = details

    val abilityScores = ScoreName.entries.associate { scoreName ->
        val stat = getStat(scoreName)
        scoreName.name.lowercase() to AbilityStat(
            score = stat.score.value,
            modifier = stat.modifier,
            savingThrow = stat.savingThrow,
            proficient = stat.proficient,
        )
    }

    return CharacterSheet(
        name = info.name.value,
        species = info.species,
        level = info.level.value,
        characterClass = info.characterClass.toOption(),
        proficiencyBonus = proficiencyBonus(),
        abilityScores = abilityScores,
        hitpoints = hitpoints(),
        currentHitpoints = currentHitPoints(),
        temporaryHitpoints = temporaryHitPoints(),
        armourClass = armourClass(),
        armourClassOverride = info.armourClassOverride,
        speed = info.speed.value,
        equipped = equippedWeapon()?.let { attackWith(it).toEquippedWeapon() },
        weapons = weapons.map { attackWith(it).toWeaponSummary() },
        conditions = playState.activeConditions(),
        features = features.map { it.toSummary(this) },
        combat = playState.combat?.toState(),
        spellcasting = spellcasting()?.toSummary(),
        items = items.map { it.toSummary(itemCount(it)) },
        hitDice = HitDiceSummary(hitDie().sides, info.level.value, remainingHitDice()),
    )
}

internal fun Attack.toWeaponSummary() = WeaponSummary(
    id = weapon.id,
    name = weapon.name.value,
    diceCount = weapon.damageDice.count,
    dieSize = weapon.damageDice.die.sides,
    damageDice = weapon.damageDice.toString(),
    damageType = weapon.damageType.toOption(),
    ability = weapon.ability.toOption(),
    magicBonus = weapon.magicBonus,
    proficient = weapon.proficient,
    attackBonus = attackBonus,
    damageBonus = damageBonus,
)

internal fun Attack.toEquippedWeapon() = EquippedWeapon(
    weaponId = weapon.id,
    name = weapon.name.value,
    attackBonus = attackBonus,
    damageDice = weapon.damageDice.toString(),
    damageBonus = damageBonus,
    damageType = weapon.damageType.toOption(),
)

internal fun Feature.toSummary(character: Character) = FeatureSummary(
    id = id,
    name = name.value,
    actionCost = actionCost.toOption(),
    uses = when (uses) {
        is UsesFormula.Fixed -> UsesOption.FIXED
        UsesFormula.CharacterLevel -> UsesOption.CHARACTER_LEVEL
        is UsesFormula.AbilityModifier -> UsesOption.ABILITY_MODIFIER
    },
    fixedUses = (uses as? UsesFormula.Fixed)?.uses ?: 1,
    ability = (uses as? UsesFormula.AbilityModifier)?.ability?.toOption() ?: AbilityOption.CHARISMA,
    recharge = recharge.toOption(),
    maxUses = character.maxUses(this),
    remainingUses = character.remainingUses(this),
)

internal fun Spellcasting.toSummary() = SpellcastingSummary(
    ability = ability.toOption(),
    saveDc = saveDc,
    attackBonus = attackBonus,
    pactMagic = pactMagic,
    recharge = if (pactMagic) RechargeOption.SHORT_REST else RechargeOption.LONG_REST,
    slots = slots.map { SlotSummary(it.level.value, it.max, it.remaining) },
)

internal fun Item.toSummary(count: Int) = ItemSummary(
    id = id,
    name = name.value,
    count = count,
    actionCost = actionCost?.toOption(),
    healing = healing?.toString(),
    healingAverage = healing?.average(),
    healingDiceCount = healing?.dice?.count,
    healingDieSize = healing?.dice?.die?.sides,
    healingBonus = healing?.bonus,
)
