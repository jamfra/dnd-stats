package com.dndstats.usecases.weapons

import com.dndstats.domain.DamageDice
import com.dndstats.domain.Name
import com.dndstats.domain.Validated
import com.dndstats.domain.Weapon
import com.dndstats.domain.WeaponDraft
import com.dndstats.domain.mapErrors
import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.WeaponAbilityOption
import com.dndstats.usecases.toDomain
import kotlin.uuid.Uuid

data class WeaponInput(
    val name: String,
    val diceCount: Int,
    val dieSize: Int,
    val damageType: DamageTypeOption?,
    val ability: WeaponAbilityOption?,
    val magicBonus: Int,
    val proficient: Boolean,
) {
    companion object {
        val AVAILABLE_DIE_SIZES: List<Int> = DamageDice.DIE_SIZES
        val MAX_NAME_LENGTH: Int = Name.MAX_LENGTH
        val DICE_COUNT_RANGE: IntRange = DamageDice.COUNT_RANGE
        val MAGIC_BONUS_RANGE: IntRange = Weapon.MAGIC_BONUS_RANGE
    }

    internal fun toWeapon(id: Uuid): Validated<Weapon, WeaponInputError> =
        WeaponDraft(name, diceCount, dieSize, damageType?.toDomain(), ability?.toDomain(), magicBonus, proficient)
            .validate(id)
            .mapErrors { it.toInputError() }
}
