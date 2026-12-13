package com.dndstats.domain

import kotlin.uuid.Uuid

@ConsistentCopyVisibility
data class Character internal constructor(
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

    constructor(details: CharacterDetails) : this(details, weapons = emptyList())

    data class StatResult(
        val score: AbilityScore,
        val savingThrow: Int,
        val proficient: Boolean,
    ) {
        val modifier: Int get() = score.modifier
    }

    fun hasWeapon(id: Uuid): Boolean = weapons.any { it.id == id }

    fun addWeapon(weapon: Weapon): Character = rebuild(weapons = weapons + weapon)

    fun replaceWeapon(weapon: Weapon): Character = rebuild(weapons = weapons.map { if (it.id == weapon.id) weapon else it })

    fun removeWeapon(id: Uuid): Character =
        rebuild(weapons = weapons.filterNot { it.id == id }, equippedWeaponId = equippedWeaponId.takeUnless { it == id })

    fun equippedWeapon(): Weapon? = weapons.firstOrNull { it.id == equippedWeaponId }

    fun equip(id: Uuid): Equip = if (hasWeapon(id)) Equip.Equipped(copy(equippedWeaponId = id)) else Equip.NotCarried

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

    fun proficiencyBonus(): Int = details.level.proficiencyBonus

    fun getStat(name: ScoreName): StatResult {
        val isProficient = name in details.characterClass.savingThrows
        val score = details.abilityScores.get(name)
        val savingThrow = if (isProficient) score.modifier + proficiencyBonus() else score.modifier
        return StatResult(score = score, savingThrow = savingThrow, proficient = isProficient)
    }

    fun hitpoints(): HitPoints = maxHitPoints(details)

    fun armourClass(): Int = armourClass(details.armourClassOverride, details.abilityScores.get(ScoreName.DEXTERITY))
}

internal fun maxHitPoints(details: CharacterDetails): HitPoints =
    details.characterClass.maxHitPoints(details.level, details.abilityScores.get(ScoreName.CONSTITUTION))

sealed interface Equip {
    data class Equipped(val character: Character) : Equip

    data object NotCarried : Equip
}
