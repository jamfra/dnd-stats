package com.dndstats.domain

object CharacterRules {
    private const val BASE_ARMOUR_CLASS = 10
    private const val MIN_HIT_POINTS_PER_LEVEL = 1

    fun armourClass(dexterityModifier: Int): Int = BASE_ARMOUR_CLASS + dexterityModifier

    fun hitPoints(hitDie: Die, level: Level, constitutionModifier: Int): Int {
        val perLevelAfterFirst = maxOf(MIN_HIT_POINTS_PER_LEVEL, hitDie.sides / 2 + 1 + constitutionModifier)
        return hitDie.sides + constitutionModifier + perLevelAfterFirst * (level.value - 1)
    }
}
