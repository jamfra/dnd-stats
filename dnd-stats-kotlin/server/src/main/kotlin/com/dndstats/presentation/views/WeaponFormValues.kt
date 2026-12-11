package com.dndstats.presentation.views

import com.dndstats.presentation.damageTypeOption
import com.dndstats.presentation.label
import com.dndstats.presentation.weaponAbilityOption
import com.dndstats.usecases.sheet.WeaponSummary
import com.dndstats.usecases.weapons.WeaponInput
import io.ktor.http.*

data class WeaponFormValues(
    val name: String = "",
    val diceCount: String = "1",
    val dieSize: String = "8",
    val damageType: String = "",
    val ability: String = "Strength",
    val magicBonus: String = "0",
    val proficient: Boolean = true,
) {
    companion object {
        fun from(parameters: Parameters) = WeaponFormValues(
            name = parameters["name"].orEmpty(),
            diceCount = parameters["diceCount"].orEmpty(),
            dieSize = parameters["dieSize"].orEmpty(),
            damageType = parameters["damageType"].orEmpty(),
            ability = parameters["ability"].orEmpty(),
            magicBonus = parameters["magicBonus"].orEmpty(),
            proficient = parameters["proficient"].let { it == "true" || it == "on" },
        )

        fun from(weapon: WeaponSummary) = WeaponFormValues(
            name = weapon.name,
            diceCount = weapon.diceCount.toString(),
            dieSize = weapon.dieSize.toString(),
            damageType = weapon.damageType.label(),
            ability = weapon.ability.label(),
            magicBonus = weapon.magicBonus.toString(),
            proficient = weapon.proficient,
        )
    }

    fun toInput() = WeaponInput(
        name = name,
        diceCount = diceCount.toIntOrNull() ?: 0,
        dieSize = dieSize.toIntOrNull() ?: 0,
        damageType = damageTypeOption(damageType),
        ability = weaponAbilityOption(ability),
        magicBonus = magicBonus.toIntOrNull() ?: -1,
        proficient = proficient,
    )
}
