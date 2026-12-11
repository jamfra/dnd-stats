package com.dndstats.domain

import kotlin.uuid.Uuid

enum class DamageType {
    ACID, BLUDGEONING, COLD, FIRE, FORCE, LIGHTNING, NECROTIC, PIERCING, POISON, PSYCHIC, RADIANT, SLASHING, THUNDER,
}

enum class WeaponAbility(val scoreName: ScoreName) {
    STRENGTH(ScoreName.STRENGTH),
    DEXTERITY(ScoreName.DEXTERITY),
}

data class DamageDice(val count: Int, val dieSize: Int) {
    init {
        require(count in COUNT_RANGE && dieSize in DIE_SIZES) { "Invalid damage dice: ${count}d$dieSize" }
    }

    override fun toString() = "${count}d$dieSize"

    companion object {
        val COUNT_RANGE = 1..10
        val DIE_SIZES: List<Int> = listOf(4, 6, 8, 10, 12, 20)
    }
}

data class Weapon(
    val id: Uuid,
    val name: String,
    val damageDice: DamageDice,
    val damageType: DamageType,
    val ability: WeaponAbility,
    val magicBonus: Int,
    val proficient: Boolean,
) {
    init {
        require(name.isNotBlank() && name.length <= MAX_NAME_LENGTH) { "Invalid weapon name: $name" }
        require(magicBonus in MAGIC_BONUS_RANGE) { "Invalid magic bonus: $magicBonus" }
    }

    companion object {
        const val MAX_NAME_LENGTH = 50
        val MAGIC_BONUS_RANGE = 0..3
    }
}

data class WeaponDraft(
    val name: String,
    val diceCount: Int,
    val dieSize: Int,
    val damageType: DamageType?,
    val ability: WeaponAbility?,
    val magicBonus: Int,
    val proficient: Boolean = true,
) {
    fun validate(id: Uuid): Validated<Weapon, WeaponError> {
        val trimmedName = name.trim()
        val type = damageType
        val weaponAbility = ability
        val errors = buildList {
            when {
                trimmedName.isBlank() -> add(WeaponError.NameRequired)
                trimmedName.length > Weapon.MAX_NAME_LENGTH -> add(WeaponError.NameTooLong(Weapon.MAX_NAME_LENGTH))
            }
            if (diceCount !in DamageDice.COUNT_RANGE) add(WeaponError.DiceCountOutOfRange(DamageDice.COUNT_RANGE))
            if (dieSize !in DamageDice.DIE_SIZES) add(WeaponError.UnsupportedDieSize(DamageDice.DIE_SIZES))
            if (type == null) add(WeaponError.UnknownDamageType)
            if (weaponAbility == null) add(WeaponError.UnknownAbility)
            if (magicBonus !in Weapon.MAGIC_BONUS_RANGE) add(WeaponError.MagicBonusOutOfRange(Weapon.MAGIC_BONUS_RANGE))
        }
        if (type == null || weaponAbility == null || errors.isNotEmpty()) return Validated.Invalid(errors)
        return Validated.Valid(
            Weapon(id, trimmedName, DamageDice(diceCount, dieSize), type, weaponAbility, magicBonus, proficient),
        )
    }
}
