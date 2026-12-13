package com.dndstats.domain

enum class CasterType { FULL, HALF, PACT, NONE }

enum class CharacterClass(
    val hitDie: Die,
    val savingThrows: List<ScoreName>,
    val spellcastingAbility: ScoreName? = null,
    val casterType: CasterType = CasterType.NONE,
) {
    BARBARIAN(Die.D12, listOf(ScoreName.STRENGTH, ScoreName.CONSTITUTION)),
    BARD(Die.D8, listOf(ScoreName.DEXTERITY, ScoreName.CHARISMA), ScoreName.CHARISMA, CasterType.FULL),
    CLERIC(Die.D8, listOf(ScoreName.WISDOM, ScoreName.CHARISMA), ScoreName.WISDOM, CasterType.FULL),
    DRUID(Die.D8, listOf(ScoreName.INTELLIGENCE, ScoreName.WISDOM), ScoreName.WISDOM, CasterType.FULL),
    FIGHTER(Die.D10, listOf(ScoreName.STRENGTH, ScoreName.CONSTITUTION)),
    MONK(Die.D8, listOf(ScoreName.STRENGTH, ScoreName.DEXTERITY)),
    PALADIN(Die.D10, listOf(ScoreName.WISDOM, ScoreName.CHARISMA), ScoreName.CHARISMA, CasterType.HALF),
    RANGER(Die.D10, listOf(ScoreName.STRENGTH, ScoreName.DEXTERITY), ScoreName.WISDOM, CasterType.HALF),
    ROGUE(Die.D8, listOf(ScoreName.DEXTERITY, ScoreName.INTELLIGENCE)),
    SORCERER(Die.D6, listOf(ScoreName.CONSTITUTION, ScoreName.CHARISMA), ScoreName.CHARISMA, CasterType.FULL),
    WARLOCK(Die.D8, listOf(ScoreName.WISDOM, ScoreName.CHARISMA), ScoreName.CHARISMA, CasterType.PACT),
    WIZARD(Die.D6, listOf(ScoreName.INTELLIGENCE, ScoreName.WISDOM), ScoreName.INTELLIGENCE, CasterType.FULL),
    ;

    fun maxHitPoints(level: Level, constitution: AbilityScore): HitPoints {
        val perLevelAfterFirst = maxOf(MIN_HIT_POINTS_PER_LEVEL, hitDie.sides / 2 + 1 + constitution.modifier)
        return HitPoints(hitDie.sides + constitution.modifier + perLevelAfterFirst * (level.value - 1))
    }

    private companion object {
        const val MIN_HIT_POINTS_PER_LEVEL = 1
    }
}
