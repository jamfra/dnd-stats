package com.dndstats.usecases.weapons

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
    WeaponError.NameRequired -> WeaponInputError.NameRequired
    is WeaponError.NameTooLong -> WeaponInputError.NameTooLong(max)
    is WeaponError.DiceCountOutOfRange -> WeaponInputError.DiceCountOutOfRange(range)
    is WeaponError.UnsupportedDieSize -> WeaponInputError.UnsupportedDieSize(allowed)
    WeaponError.UnknownDamageType -> WeaponInputError.UnknownDamageType
    WeaponError.UnknownAbility -> WeaponInputError.UnknownAbility
    is WeaponError.MagicBonusOutOfRange -> WeaponInputError.MagicBonusOutOfRange(range)
}
