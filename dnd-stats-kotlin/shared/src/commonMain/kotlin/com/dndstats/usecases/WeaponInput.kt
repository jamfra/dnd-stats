package com.dndstats.usecases

import com.dndstats.domain.DamageDice
import com.dndstats.domain.DamageType
import com.dndstats.domain.Validated
import com.dndstats.domain.Weapon
import com.dndstats.domain.WeaponAbility
import com.dndstats.domain.WeaponDraft
import com.dndstats.domain.mapErrors
import kotlin.uuid.Uuid

data class WeaponInput(
    val name: String,
    val diceCount: Int,
    val dieSize: Int,
    val damageType: String,
    val ability: String,
    val magicBonus: Int,
    val proficient: Boolean,
) {
    companion object {
        val AVAILABLE_DIE_SIZES: List<Int> = DamageDice.DIE_SIZES
        val AVAILABLE_DAMAGE_TYPES: List<String> = DamageType.entries.map { it.displayName }
        val AVAILABLE_ABILITIES: List<String> = WeaponAbility.entries.map { it.displayName }
    }

    internal fun toWeapon(id: Uuid): Validated<Weapon, WeaponInputError> =
        WeaponDraft(name, diceCount, dieSize, damageType, ability, magicBonus, proficient)
            .validate(id)
            .mapErrors { it.toInputError() }
}
