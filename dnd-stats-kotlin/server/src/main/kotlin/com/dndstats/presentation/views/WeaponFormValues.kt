package com.dndstats.presentation.views

import com.dndstats.usecases.GetCharacterSheet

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
        fun from(weapon: GetCharacterSheet.WeaponSummary) = WeaponFormValues(
            name = weapon.name,
            diceCount = weapon.diceCount.toString(),
            dieSize = weapon.dieSize.toString(),
            damageType = weapon.damageType,
            ability = weapon.ability,
            magicBonus = weapon.magicBonus.toString(),
            proficient = weapon.proficient,
        )
    }
}
