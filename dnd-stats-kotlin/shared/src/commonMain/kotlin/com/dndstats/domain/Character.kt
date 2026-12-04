package com.dndstats.domain

import kotlin.uuid.Uuid

data class Character(
    private val details: CharacterDetails,
    private val weapons: List<Weapon> = emptyList(),
) {
    data class StatResult(
        val score: Int,
        val modifier: Int,
        val savingThrow: Int,
        val proficient: Boolean,
    )

    fun details(): CharacterDetails = details

    fun weapons(): List<Weapon> = weapons

    fun hasWeapon(id: Uuid): Boolean = weapons.any { it.id == id }

    fun addWeapon(weapon: Weapon): Character = copy(weapons = weapons + weapon)

    fun replaceWeapon(weapon: Weapon): Character = copy(
        weapons = weapons.map { if (it.id == weapon.id) weapon else it }
    )

    fun removeWeapon(id: Uuid): Character = copy(weapons = weapons.filterNot { it.id == id })

    fun withDetails(details: CharacterDetails): Character = copy(details = details)

    fun proficiencyBonus(): Int = ((details.level - 1) / LEVELS_PER_PROFICIENCY_STEP) + BASE_PROFICIENCY_BONUS

    fun getStat(name: ScoreName): StatResult {
        val isProficient = name in details.characterClass.savingThrows
        val scoreResult = details.abilityScores.get(name)
        val savingThrow = if (isProficient) scoreResult.modifier + proficiencyBonus() else scoreResult.modifier

        return StatResult(
            score = scoreResult.score,
            modifier = scoreResult.modifier,
            savingThrow = savingThrow,
            proficient = isProficient,
        )
    }

    fun hitpoints(): Int {
        val hitDie = details.characterClass.hitDie
        val conModifier = details.abilityScores.get(ScoreName.CONSTITUTION).modifier
        val perLevelAfterFirst = maxOf(MIN_HIT_POINTS_PER_LEVEL, hitDie / 2 + 1 + conModifier)
        return hitDie + conModifier + perLevelAfterFirst * (details.level - 1)
    }

    fun armourClass(): Int = details.armourClassOverride ?: (details.abilityScores.get(ScoreName.DEXTERITY).modifier + BASE_ARMOUR_CLASS)

    private companion object {
        const val LEVELS_PER_PROFICIENCY_STEP = 4
        const val BASE_PROFICIENCY_BONUS = 2
        const val BASE_ARMOUR_CLASS = 10
        const val MIN_HIT_POINTS_PER_LEVEL = 1
    }
}
