package com.dndstats.domain

sealed interface WeaponError {
    data class InvalidName(val error: NameError) : WeaponError

    data class InvalidDice(val error: DiceError) : WeaponError

    data object UnknownDamageType : WeaponError

    data object UnknownAbility : WeaponError

    data class MagicBonusOutOfRange(val range: IntRange) : WeaponError
}
