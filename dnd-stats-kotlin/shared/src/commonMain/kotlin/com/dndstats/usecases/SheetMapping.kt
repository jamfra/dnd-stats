package com.dndstats.usecases

import com.dndstats.domain.Attack
import com.dndstats.domain.Character
import com.dndstats.domain.Feature
import com.dndstats.domain.Item
import com.dndstats.domain.Recharge
import com.dndstats.domain.ScoreName
import com.dndstats.domain.Spellcasting
import com.dndstats.domain.UsesFormula
import com.dndstats.domain.UsesKind
import com.dndstats.domain.attackWith
import com.dndstats.domain.currentHitPoints
import com.dndstats.domain.hitDieSize
import com.dndstats.domain.maxUses
import com.dndstats.domain.remainingHitDice
import com.dndstats.domain.remainingUses
import com.dndstats.domain.spellcasting
import com.dndstats.domain.temporaryHitPoints

internal fun Character.toSheet(): CharacterSheet {
    val info = details()

    val abilityScores = ScoreName.entries.associate { scoreName ->
        val stat = getStat(scoreName)
        scoreName.name.lowercase() to AbilityStat(
            score = stat.score,
            modifier = stat.modifier,
            savingThrow = stat.savingThrow,
            proficient = stat.proficient,
        )
    }

    return CharacterSheet(
        name = info.name,
        species = info.species,
        level = info.level,
        characterClass = info.characterClass.displayName,
        proficiencyBonus = proficiencyBonus(),
        abilityScores = abilityScores,
        hitpoints = hitpoints(),
        currentHitpoints = currentHitPoints(),
        temporaryHitpoints = temporaryHitPoints(),
        armourClass = armourClass(),
        armourClassOverride = info.armourClassOverride,
        speed = info.speed,
        equipped = equippedWeapon()?.let { attackWith(it).toEquippedWeapon() },
        weapons = weapons().map { attackWith(it).toWeaponSummary() },
        conditions = playState.activeConditions(),
        features = features.map { it.toSummary(this) },
        combat = playState.combat?.toState(),
        spellcasting = spellcasting()?.toSummary(),
        items = items.map { it.toSummary() },
        hitDice = HitDiceSummary(hitDieSize(), info.level, remainingHitDice()),
    )
}

internal fun Attack.toWeaponSummary() = WeaponSummary(
    id = weapon.id,
    name = weapon.name,
    diceCount = weapon.damageDice.count,
    dieSize = weapon.damageDice.dieSize,
    damageDice = weapon.damageDice.toString(),
    damageType = weapon.damageType.displayName,
    ability = weapon.ability.displayName,
    magicBonus = weapon.magicBonus,
    proficient = weapon.proficient,
    attackBonus = attackBonus,
    damageBonus = damageBonus,
)

internal fun Attack.toEquippedWeapon() = EquippedWeapon(
    weaponId = weapon.id,
    name = weapon.name,
    attackBonus = attackBonus,
    damageDice = weapon.damageDice.toString(),
    damageBonus = damageBonus,
    damageType = weapon.damageType.displayName,
)

internal fun Feature.toSummary(character: Character) = FeatureSummary(
    id = id,
    name = name,
    actionCost = actionCost.displayName,
    uses = when (uses) {
        is UsesFormula.Fixed -> UsesKind.FIXED.displayName
        UsesFormula.CharacterLevel -> UsesKind.CHARACTER_LEVEL.displayName
        is UsesFormula.AbilityModifier -> UsesKind.ABILITY_MODIFIER.displayName
    },
    fixedUses = (uses as? UsesFormula.Fixed)?.uses ?: 1,
    ability = (uses as? UsesFormula.AbilityModifier)?.ability?.displayName ?: ScoreName.CHARISMA.displayName,
    recharge = recharge.displayName,
    maxUses = character.maxUses(this),
    remainingUses = character.remainingUses(this),
)

internal fun Spellcasting.toSummary() = SpellcastingSummary(
    ability = ability.displayName,
    saveDc = saveDc,
    attackBonus = attackBonus,
    pactMagic = pactMagic,
    recharge = if (pactMagic) Recharge.SHORT_REST.displayName else Recharge.LONG_REST.displayName,
    slots = slots.map { SlotSummary(it.level, it.max, it.remaining) },
)

internal fun Item.toSummary() = ItemSummary(
    id = id,
    name = name,
    count = count,
    actionCost = actionCost?.displayName,
    healing = healing?.toString(),
    healingAverage = healing?.average(),
    healingDiceCount = healing?.diceCount,
    healingDieSize = healing?.dieSize,
    healingBonus = healing?.bonus,
)
