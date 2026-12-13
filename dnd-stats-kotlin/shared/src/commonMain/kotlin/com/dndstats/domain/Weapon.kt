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
    fun validate(id: Uuid): Validated<Weapon, WeaponError> = validate {
        val validName = field(Name.of(name).mapErrors(WeaponError::InvalidName))
        val dice = field(Dice.of(diceCount, dieSize).mapErrors(WeaponError::InvalidDice))
        val type = required(damageType, WeaponError.UnknownDamageType)
        val weaponAbility = required(ability, WeaponError.UnknownAbility)
        check(magicBonus in Weapon.MAGIC_BONUS_RANGE) { WeaponError.MagicBonusOutOfRange(Weapon.MAGIC_BONUS_RANGE) }
        build {
            Weapon(
                id = id,
                name = validName(),
                damageDice = dice(),
                damageType = type(),
                ability = weaponAbility(),
                magicBonus = magicBonus,
                proficient = proficient,
            )
        }
    }
}
