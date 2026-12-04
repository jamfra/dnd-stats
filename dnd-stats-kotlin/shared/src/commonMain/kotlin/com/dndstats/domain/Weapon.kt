package com.dndstats.domain

import kotlin.uuid.Uuid

enum class DamageType {
    ACID, BLUDGEONING, COLD, FIRE, FORCE, LIGHTNING, NECROTIC, PIERCING, POISON, PSYCHIC, RADIANT, SLASHING, THUNDER;

    val displayName: String = name.lowercase()

    companion object {
        fun from(value: String): DamageType? = entries.firstOrNull { it.name.equals(value.trim(), ignoreCase = true) }
    }
}

enum class WeaponAbility(val displayName: String, val scoreName: ScoreName) {
    STRENGTH("Strength", ScoreName.STRENGTH),
    DEXTERITY("Dexterity", ScoreName.DEXTERITY);

    companion object {
        fun from(
            value: String
        ): WeaponAbility? = entries.firstOrNull { it.name.equals(value.trim(), ignoreCase = true) }
    }
}

data class DamageDice(val count: Int, val dieSize: Int) {
    override fun toString() = "${count}d$dieSize"

    companion object {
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
)
