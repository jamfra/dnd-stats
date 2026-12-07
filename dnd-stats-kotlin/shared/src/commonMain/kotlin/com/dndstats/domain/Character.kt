package com.dndstats.domain

import kotlin.uuid.Uuid

data class Character(
    private val details: CharacterDetails,
    private val weapons: List<Weapon> = emptyList(),
    private val equippedWeaponId: Uuid? = null,
    val playState: PlayState = PlayState(),
    val features: List<Feature> = emptyList(),
    val items: List<Item> = emptyList(),
    val buildVersion: Int = 0,
) {
    init {
        require(equippedWeaponId == null || hasWeapon(equippedWeaponId)) { "Equipped weapon $equippedWeaponId is not carried" }
        require(playState.damageTaken <= hitpoints()) {
            "Damage taken ${playState.damageTaken} exceeds max hit points ${hitpoints()}"
        }
        require(playState.spentSlots.all { (level, spent) -> spent <= (maxSlots(details)[level] ?: 0) }) {
            "Spent slots ${playState.spentSlots} exceed the slots for this character"
        }
        require(playState.spentHitDice <= details.level) {
            "Spent hit dice ${playState.spentHitDice} exceed level ${details.level}"
        }
        require((playState.combat?.feetMoved ?: 0) <= details.speed) { "Feet moved exceeds speed ${details.speed}" }
        require(playState.spentUses.all { (id, spent) -> features.any { it.id == id && spent <= it.maxUses(details) } }) {
            "Spent uses ${playState.spentUses} do not match the features"
        }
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

    fun addWeapon(weapon: Weapon): Character = copy(weapons = weapons + weapon, buildVersion = buildVersion + 1)

    fun replaceWeapon(weapon: Weapon): Character = copy(
        weapons = weapons.map { if (it.id == weapon.id) weapon else it },
        buildVersion = buildVersion + 1,
    )

    fun removeWeapon(id: Uuid): Character = copy(
        weapons = weapons.filterNot { it.id == id },
        equippedWeaponId = equippedWeaponId.takeUnless { it == id },
        buildVersion = buildVersion + 1,
    )

    fun equippedWeapon(): Weapon? = weapons.firstOrNull { it.id == equippedWeaponId }

    fun equip(id: Uuid): Character {
        require(hasWeapon(id)) { "Cannot equip weapon $id that is not carried" }
        return copy(equippedWeaponId = id)
    }

    fun unequip(): Character = copy(equippedWeaponId = null)

    fun withDetails(details: CharacterDetails): Character {
        val damageTaken = playState.damageTaken.coerceAtMost(maxHitPoints(details))
        val combat = playState.combat?.let { it.copy(feetMoved = it.feetMoved.coerceAtMost(details.speed)) }
        val clamped = playState.copy(
            damageTaken = damageTaken,
            spentUses = clampSpentUses(playState.spentUses, features, details),
            combat = combat,
            spentSlots = clampSpentSlots(playState.spentSlots, details),
            spentHitDice = playState.spentHitDice.coerceAtMost(details.level),
        )
        return copy(details = details, playState = clamped, buildVersion = buildVersion + 1)
    }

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

private fun maxHitPoints(details: CharacterDetails): Int = CharacterRules.hitPoints(
    hitDie = details.characterClass.hitDie,
    level = details.level,
    constitutionModifier = details.abilityScores.get(ScoreName.CONSTITUTION).modifier,
)

internal fun clampSpentUses(spentUses: Map<Uuid, Int>, features: List<Feature>, details: CharacterDetails): Map<Uuid, Int> =
    features.mapNotNull { feature ->
        val spent = minOf(spentUses[feature.id] ?: 0, feature.maxUses(details))
        if (spent > 0) feature.id to spent else null
    }.toMap()
