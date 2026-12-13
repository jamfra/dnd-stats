package com.dndstats.domain

import kotlin.uuid.Uuid

data class Character(
    val details: CharacterDetails,
    val weapons: List<Weapon> = emptyList(),
    val equippedWeaponId: Uuid? = null,
    val playState: PlayState = PlayState(),
    val features: List<Feature> = emptyList(),
    val items: List<Item> = emptyList(),
    val buildVersion: Int = 0,
) {
    init {
        require(equippedWeaponId == null || hasWeapon(equippedWeaponId)) { "Equipped weapon $equippedWeaponId is not carried" }
        require(playState == playState.fittedTo(details, features, items)) { "Play state $playState does not fit the build" }
    }

    data class StatResult(
        val score: Int,
        val modifier: Int,
        val savingThrow: Int,
        val proficient: Boolean,
    )

    fun hasWeapon(id: Uuid): Boolean = weapons.any { it.id == id }

    fun addWeapon(weapon: Weapon): Character = rebuild(weapons = weapons + weapon)

    fun replaceWeapon(weapon: Weapon): Character = rebuild(weapons = weapons.map { if (it.id == weapon.id) weapon else it })

    fun removeWeapon(id: Uuid): Character =
        rebuild(weapons = weapons.filterNot { it.id == id }, equippedWeaponId = equippedWeaponId.takeUnless { it == id })

    fun equippedWeapon(): Weapon? = weapons.firstOrNull { it.id == equippedWeaponId }

    fun equip(id: Uuid): Character {
        require(hasWeapon(id)) { "Cannot equip weapon $id that is not carried" }
        return copy(equippedWeaponId = id)
    }

    fun unequip(): Character = copy(equippedWeaponId = null)

    fun withDetails(details: CharacterDetails): Character = rebuild(details = details)

    internal fun rebuild(
        details: CharacterDetails = this.details,
        weapons: List<Weapon> = this.weapons,
        equippedWeaponId: Uuid? = this.equippedWeaponId,
        features: List<Feature> = this.features,
        items: List<Item> = this.items,
        playState: PlayState = this.playState,
    ): Character = copy(
        details = details,
        weapons = weapons,
        equippedWeaponId = equippedWeaponId,
        features = features,
        items = items,
        playState = playState.fittedTo(details, features, items),
        buildVersion = buildVersion + 1,
    )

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

    fun hitpoints(): Int = maxHitPoints(details)

    fun armourClass(): Int =
        details.armourClassOverride ?: CharacterRules.armourClass(details.abilityScores.get(ScoreName.DEXTERITY).modifier)
}

internal fun maxHitPoints(details: CharacterDetails): Int = CharacterRules.hitPoints(
    hitDie = details.characterClass.hitDie,
    level = details.level,
    constitutionModifier = details.abilityScores.get(ScoreName.CONSTITUTION).modifier,
)
