package com.dndstats.domain

data class Attack(
    val weapon: Weapon,
    val attackBonus: Int,
    val damageBonus: Int,
)

fun Character.attackWith(weapon: Weapon): Attack {
    val abilityModifier = getStat(weapon.ability.scoreName).modifier
    val proficiency = if (weapon.proficient) proficiencyBonus() else 0
    return Attack(
        weapon = weapon,
        attackBonus = abilityModifier + proficiency + weapon.magicBonus,
        damageBonus = abilityModifier + weapon.magicBonus,
    )
}
