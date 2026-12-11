package com.dndstats.presentation.responses

import com.dndstats.presentation.label
import com.dndstats.usecases.character.ListCharacters
import com.dndstats.usecases.sheet.CharacterSheet
import kotlinx.serialization.Serializable

@Serializable
data class CharacterSheetResponse(
    val name: String,
    val species: String,
    val level: Int,
    val characterClass: String,
    val proficiencyBonus: Int,
    val abilityScores: Map<String, StatResponse>,
    val hitpoints: Int,
    val armourClass: Int,
    val armourClassOverride: Int?,
    val speed: Int,
    val equipped: EquippedWeaponResponse?,
    val weapons: List<WeaponResponse>,
)

@Serializable
data class StatResponse(
    val score: Int,
    val modifier: Int,
    val savingThrow: Int,
    val proficient: Boolean,
)

@Serializable
data class WeaponResponse(
    val id: String,
    val name: String,
    val diceCount: Int,
    val dieSize: Int,
    val damageDice: String,
    val damageType: String,
    val ability: String,
    val magicBonus: Int,
    val proficient: Boolean,
    val attackBonus: Int,
    val damageBonus: Int,
)

@Serializable
data class EquippedWeaponResponse(
    val weaponId: String,
    val name: String,
    val attackBonus: Int,
    val damageDice: String,
    val damageBonus: Int,
    val damageType: String,
)

@Serializable
data class CharacterSummaryResponse(
    val id: String,
    val name: String,
    val species: String,
    val characterClass: String,
    val level: Int,
    val armourClass: Int,
    val hitpoints: Int,
)

fun CharacterSheet.toResponse() = CharacterSheetResponse(
    name = name,
    species = species,
    level = level,
    characterClass = characterClass.label(),
    proficiencyBonus = proficiencyBonus,
    abilityScores = abilityScores.mapValues { (_, stat) -> StatResponse(stat.score, stat.modifier, stat.savingThrow, stat.proficient) },
    hitpoints = hitpoints,
    armourClass = armourClass,
    armourClassOverride = armourClassOverride,
    speed = speed,
    equipped = equipped?.let {
        EquippedWeaponResponse(
            weaponId = it.weaponId.toString(),
            name = it.name,
            attackBonus = it.attackBonus,
            damageDice = it.damageDice,
            damageBonus = it.damageBonus,
            damageType = it.damageType.label(),
        )
    },
    weapons = weapons.map { weapon ->
        WeaponResponse(
            id = weapon.id.toString(),
            name = weapon.name,
            diceCount = weapon.diceCount,
            dieSize = weapon.dieSize,
            damageDice = weapon.damageDice,
            damageType = weapon.damageType.label(),
            ability = weapon.ability.label(),
            magicBonus = weapon.magicBonus,
            proficient = weapon.proficient,
            attackBonus = weapon.attackBonus,
            damageBonus = weapon.damageBonus,
        )
    },
)

fun ListCharacters.CharacterSummary.toResponse() = CharacterSummaryResponse(
    id = id.toString(),
    name = name,
    species = species,
    characterClass = characterClass.label(),
    level = level,
    armourClass = armourClass,
    hitpoints = hitpoints,
)
