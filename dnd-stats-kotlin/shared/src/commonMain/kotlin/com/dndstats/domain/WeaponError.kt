package com.dndstats.domain

sealed interface WeaponError {
    data object UnknownDamageType : WeaponError

    data object UnknownAbility : WeaponError

    data class MagicBonusOutOfRange(val range: IntRange) : WeaponError
}
