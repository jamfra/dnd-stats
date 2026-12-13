package com.dndstats.domain

sealed interface WeaponError {
    data class DiceCountOutOfRange(val range: IntRange) : WeaponError

    data class UnsupportedDieSize(val allowed: List<Int>) : WeaponError

    data object UnknownDamageType : WeaponError

    data object UnknownAbility : WeaponError

    data class MagicBonusOutOfRange(val range: IntRange) : WeaponError
}
