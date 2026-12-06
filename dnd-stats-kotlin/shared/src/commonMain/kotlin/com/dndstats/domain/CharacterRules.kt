package com.dndstats.domain

object CharacterRules {
    private const val BASE_SCORE = 10
    private const val LEVELS_PER_PROFICIENCY_STEP = 4
    private const val BASE_PROFICIENCY_BONUS = 2
    private const val BASE_ARMOUR_CLASS = 10
    private const val MIN_HIT_POINTS_PER_LEVEL = 1

    fun modifier(score: Int): Int = (score - BASE_SCORE).floorDiv(2)

    fun proficiencyBonus(level: Int): Int = ((level - 1) / LEVELS_PER_PROFICIENCY_STEP) + BASE_PROFICIENCY_BONUS

    fun armourClass(dexterityModifier: Int): Int = BASE_ARMOUR_CLASS + dexterityModifier

    fun hitPoints(hitDie: Int, level: Int, constitutionModifier: Int): Int {
        val perLevelAfterFirst = maxOf(MIN_HIT_POINTS_PER_LEVEL, hitDie / 2 + 1 + constitutionModifier)
        return hitDie + constitutionModifier + perLevelAfterFirst * (level - 1)
    }
}
