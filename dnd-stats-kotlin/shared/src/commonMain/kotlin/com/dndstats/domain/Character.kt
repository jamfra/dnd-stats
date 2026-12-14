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
        require(equippedWeaponId == null || weapons.any { it.id == equippedWeaponId }) {
            "Equipped weapon $equippedWeaponId is not carried"
        }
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

    internal fun withPlayState(playState: PlayState): Character = copy(playState = playState)

    internal fun withEquippedWeapon(id: Uuid?): Character = copy(equippedWeaponId = id)

    fun proficiencyBonus(): Int = details.level.proficiencyBonus

    fun getStat(name: ScoreName): StatResult {
        val isProficient = name in details.characterClass.savingThrows
        val score = details.abilityScores.get(name)
        val savingThrow = if (isProficient) score.modifier + proficiencyBonus() else score.modifier
        return StatResult(score = score, savingThrow = savingThrow, proficient = isProficient)
    }

    fun maxHitPoints(): HitPoints = maxHitPoints(details)

    fun armourClass(): Int = armourClass(details.armourClassOverride, details.abilityScores.get(ScoreName.DEXTERITY))
}

internal fun maxHitPoints(details: CharacterDetails): HitPoints =
    details.characterClass.maxHitPoints(details.level, details.abilityScores.get(ScoreName.CONSTITUTION))
