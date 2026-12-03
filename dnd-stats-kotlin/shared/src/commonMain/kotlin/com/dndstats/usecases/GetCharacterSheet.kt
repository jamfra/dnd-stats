package com.dndstats.usecases

import com.dndstats.domain.ScoreName
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

class GetCharacterSheet(private val store: CharacterStore) {
    data class Input(val id: Uuid)

    data class Output(val sheet: SheetDto)

    @Serializable
    data class SheetDto(
        val name: String,
        val species: String,
        val level: Int,
        val characterClass: String,
        val proficiencyBonus: Int,
        val abilityScores: Map<String, StatDto>,
        val hitpoints: Int,
        val armourClass: Int,
        val armourClassOverride: Int? = null,
        val equipped: String? = null,
        val weapons: List<WeaponDto> = emptyList(),
    )

    @Serializable
    data class WeaponDto(
        val id: String,
        val name: String,
        val diceCount: Int,
        val dieSize: Int,
        val damageDice: String,
        val damageType: String,
        val ability: String,
        val magicBonus: Int,
        val proficient: Boolean,
    )

    @Serializable
    data class StatDto(
        val score: Int,
        val modifier: Int,
        val savingThrow: Int,
        val proficient: Boolean,
    )

    fun execute(input: Input): Output {
        val character = store.get(input.id)
        val info = character.basicInfo()

        val abilityScores = ScoreName.entries.associate { scoreName ->
            val stat = character.getStat(scoreName)
            scoreName.name.lowercase() to StatDto(
                score = stat.score,
                modifier = stat.modifier,
                savingThrow = stat.savingThrow,
                proficient = stat.proficient,
            )
        }

        return Output(
            sheet = SheetDto(
                name = info.name,
                species = info.species,
                level = info.level,
                characterClass = info.characterClass,
                proficiencyBonus = character.proficiencyBonus(),
                abilityScores = abilityScores,
                hitpoints = character.hitpoints(),
                armourClass = character.armourClass(),
                armourClassOverride = info.armourClassOverride,
                equipped = null,
                weapons = character.weapons().map { weapon ->
                    WeaponDto(
                        id = weapon.id.toString(),
                        name = weapon.name,
                        diceCount = weapon.damageDice.count,
                        dieSize = weapon.damageDice.dieSize,
                        damageDice = weapon.damageDice.toString(),
                        damageType = weapon.damageType.displayName,
                        ability = weapon.ability.displayName,
                        magicBonus = weapon.magicBonus,
                        proficient = weapon.proficient,
                    )
                },
            )
        )
    }
}
