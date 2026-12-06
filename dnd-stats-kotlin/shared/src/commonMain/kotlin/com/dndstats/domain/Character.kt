package com.dndstats.domain

import kotlin.uuid.Uuid

data class Character(
    private val details: CharacterDetails,
    private val weapons: List<Weapon> = emptyList(),
    private val equippedWeaponId: Uuid? = null,
) {
    init {
        require(equippedWeaponId == null || hasWeapon(equippedWeaponId)) { "Equipped weapon $equippedWeaponId is not carried" }
    }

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

    fun removeWeapon(id: Uuid): Character = copy(
        weapons = weapons.filterNot { it.id == id },
        equippedWeaponId = equippedWeaponId.takeUnless { it == id },
    )

    fun equippedWeapon(): Weapon? = weapons.firstOrNull { it.id == equippedWeaponId }

    fun equip(id: Uuid): Character {
        require(hasWeapon(id)) { "Cannot equip weapon $id that is not carried" }
        return copy(equippedWeaponId = id)
    }

    fun unequip(): Character = copy(equippedWeaponId = null)

    fun withDetails(details: CharacterDetails): Character = copy(details = details)

    fun proficiencyBonus(): Int = CharacterRules.proficiencyBonus(details.level)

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

    fun hitpoints(): Int = CharacterRules.hitPoints(
        hitDie = details.characterClass.hitDie,
        level = details.level,
        constitutionModifier = details.abilityScores.get(ScoreName.CONSTITUTION).modifier,
    )

    fun armourClass(): Int =
        details.armourClassOverride ?: CharacterRules.armourClass(details.abilityScores.get(ScoreName.DEXTERITY).modifier)
}
