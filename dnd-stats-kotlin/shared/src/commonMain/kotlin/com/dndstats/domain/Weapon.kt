package com.dndstats.domain

import kotlin.uuid.Uuid

enum class DamageType {
    ACID, BLUDGEONING, COLD, FIRE, FORCE, LIGHTNING, NECROTIC, PIERCING, POISON, PSYCHIC, RADIANT, SLASHING, THUNDER,
}

enum class WeaponAbility(val scoreName: ScoreName) {
    STRENGTH(ScoreName.STRENGTH),
    DEXTERITY(ScoreName.DEXTERITY),
}

data class Weapon(
    val id: Uuid,
    val name: Name,
    val damageDice: Dice,
    val damageType: DamageType,
    val ability: WeaponAbility,
    val magicBonus: Int,
    val proficient: Boolean,
) {
    init {
        require(magicBonus in MAGIC_BONUS_RANGE) { "Invalid magic bonus: $magicBonus" }
    }

    companion object {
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
        val validName = Name.of(name)
        val dice = Dice.of(diceCount, dieSize)
        val type = damageType
        val weaponAbility = ability
        val errors = buildList {
            addAll(validName.errorsOrEmpty())
            addAll(dice.errorsOrEmpty())
            if (type == null) add(WeaponError.UnknownDamageType)
            if (weaponAbility == null) add(WeaponError.UnknownAbility)
            if (magicBonus !in Weapon.MAGIC_BONUS_RANGE) add(WeaponError.MagicBonusOutOfRange(Weapon.MAGIC_BONUS_RANGE))
        }
        if (type == null || weaponAbility == null || errors.isNotEmpty()) return Validated.Invalid(errors)
        return Validated.Valid(
            Weapon(
                id = id,
                name = checkNotNull(validName.valueOrNull()),
                damageDice = checkNotNull(dice.valueOrNull()),
                damageType = type,
                ability = weaponAbility,
                magicBonus = magicBonus,
                proficient = proficient,
            ),
        )
    }
}
