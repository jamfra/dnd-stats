package com.dndstats.domain

import kotlin.uuid.Uuid

class Character(
    private val name: String,
    private val species: String,
    private val characterClass: String,
    private val level: Int,
    private val abilityScores: AbilityScores = AbilityScores.default(),
    private val armourClassOverride: Int? = null,
    private val weapons: List<Weapon> = emptyList(),
) {
    data class BasicInfo(
        val name: String,
        val species: String,
        val level: Int,
        val characterClass: String,
        val armourClassOverride: Int? = null,
    )

    data class StatResult(
        val score: Int,
        val modifier: Int,
        val savingThrow: Int,
        val proficient: Boolean,
    )

    private val dndClass: CharacterClass? = CharacterClass.from(characterClass)

    fun basicInfo() = BasicInfo(
        name = name,
        species = species,
        level = level,
        characterClass = characterClass,
        armourClassOverride = armourClassOverride,
    )

    fun weapons(): List<Weapon> = weapons

    fun hasWeapon(id: Uuid): Boolean = weapons.any { it.id == id }

    fun addWeapon(weapon: Weapon): Character = copy(weapons = weapons + weapon)

    fun replaceWeapon(weapon: Weapon): Character =
        copy(weapons = weapons.map { if (it.id == weapon.id) weapon else it })

    fun removeWeapon(id: Uuid): Character = copy(weapons = weapons.filterNot { it.id == id })

    fun withDetails(
        name: String,
        species: String,
        characterClass: String,
        level: Int,
        abilityScores: AbilityScores,
        armourClassOverride: Int?,
    ): Character = Character(name, species, characterClass, level, abilityScores, armourClassOverride, weapons)

    fun proficiencyBonus(): Int = ((level - 1) / LEVELS_PER_PROFICIENCY_STEP) + BASE_PROFICIENCY_BONUS

    fun getStat(name: ScoreName): StatResult {
        val isProficient = proficiencies().contains(name)
        val scoreResult = abilityScores.get(name)
        val savingThrow = if (isProficient) scoreResult.modifier + proficiencyBonus() else scoreResult.modifier

        return StatResult(
            score = scoreResult.score,
            modifier = scoreResult.modifier,
            savingThrow = savingThrow,
            proficient = isProficient,
        )
    }

    fun hitpoints(): Int = hitDie() + abilityScores.get(ScoreName.CONSTITUTION).modifier

    fun armourClass(): Int = armourClassOverride ?: (abilityScores.get(ScoreName.DEXTERITY).modifier + BASE_ARMOUR_CLASS)

    private fun hitDie(): Int = dndClass?.hitDie ?: DEFAULT_HIT_DIE

    private fun proficiencies(): List<ScoreName> = dndClass?.savingThrows ?: emptyList()

    private fun copy(weapons: List<Weapon>) =
        Character(name, species, characterClass, level, abilityScores, armourClassOverride, weapons)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Character) return false
        return name == other.name &&
            species == other.species &&
            characterClass == other.characterClass &&
            level == other.level &&
            abilityScores == other.abilityScores &&
            armourClassOverride == other.armourClassOverride &&
            weapons == other.weapons
    }

    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + species.hashCode()
        result = 31 * result + characterClass.hashCode()
        result = 31 * result + level
        result = 31 * result + abilityScores.hashCode()
        result = 31 * result + (armourClassOverride?.hashCode() ?: 0)
        result = 31 * result + weapons.hashCode()
        return result
    }

    private companion object {
        const val LEVELS_PER_PROFICIENCY_STEP = 4
        const val BASE_PROFICIENCY_BONUS = 2
        const val BASE_ARMOUR_CLASS = 10
        const val DEFAULT_HIT_DIE = 10
    }
}
