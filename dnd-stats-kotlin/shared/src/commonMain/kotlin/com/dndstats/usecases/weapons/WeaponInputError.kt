package com.dndstats.usecases.weapons

import com.dndstats.domain.DiceError
import com.dndstats.domain.NameError
import com.dndstats.domain.WeaponError

sealed interface WeaponInputError {
    data object NameRequired : WeaponInputError

    data class NameTooLong(val max: Int) : WeaponInputError

    data class DiceCountOutOfRange(val range: IntRange) : WeaponInputError

    data class UnsupportedDieSize(val allowed: List<Int>) : WeaponInputError

    data object UnknownDamageType : WeaponInputError

    data object UnknownAbility : WeaponInputError

    data class MagicBonusOutOfRange(val range: IntRange) : WeaponInputError
}

internal fun WeaponError.toInputError(): WeaponInputError = when (this) {
    NameError.Required -> WeaponInputError.NameRequired
    is NameError.TooLong -> WeaponInputError.NameTooLong(max)
    is DiceError.CountOutOfRange -> WeaponInputError.DiceCountOutOfRange(range)
    is DiceError.UnsupportedDie -> WeaponInputError.UnsupportedDieSize(allowed.map { it.sides })
    WeaponError.UnknownDamageType -> WeaponInputError.UnknownDamageType
    WeaponError.UnknownAbility -> WeaponInputError.UnknownAbility
    is WeaponError.MagicBonusOutOfRange -> WeaponInputError.MagicBonusOutOfRange(range)
}
