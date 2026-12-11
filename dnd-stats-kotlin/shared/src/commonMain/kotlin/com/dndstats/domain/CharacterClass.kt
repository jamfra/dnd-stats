package com.dndstats.domain

enum class CasterType { FULL, HALF, PACT, NONE }

enum class CharacterClass(
    val hitDie: Int,
    val savingThrows: List<ScoreName>,
    val spellcastingAbility: ScoreName? = null,
    val casterType: CasterType = CasterType.NONE,
) {
    BARBARIAN(12, listOf(ScoreName.STRENGTH, ScoreName.CONSTITUTION)),
    BARD(8, listOf(ScoreName.DEXTERITY, ScoreName.CHARISMA), ScoreName.CHARISMA, CasterType.FULL),
    CLERIC(8, listOf(ScoreName.WISDOM, ScoreName.CHARISMA), ScoreName.WISDOM, CasterType.FULL),
    DRUID(8, listOf(ScoreName.INTELLIGENCE, ScoreName.WISDOM), ScoreName.WISDOM, CasterType.FULL),
    FIGHTER(10, listOf(ScoreName.STRENGTH, ScoreName.CONSTITUTION)),
    MONK(8, listOf(ScoreName.STRENGTH, ScoreName.DEXTERITY)),
    PALADIN(10, listOf(ScoreName.WISDOM, ScoreName.CHARISMA), ScoreName.CHARISMA, CasterType.HALF),
    RANGER(10, listOf(ScoreName.STRENGTH, ScoreName.DEXTERITY), ScoreName.WISDOM, CasterType.HALF),
    ROGUE(8, listOf(ScoreName.DEXTERITY, ScoreName.INTELLIGENCE)),
    SORCERER(6, listOf(ScoreName.CONSTITUTION, ScoreName.CHARISMA), ScoreName.CHARISMA, CasterType.FULL),
    WARLOCK(8, listOf(ScoreName.WISDOM, ScoreName.CHARISMA), ScoreName.CHARISMA, CasterType.PACT),
    WIZARD(6, listOf(ScoreName.INTELLIGENCE, ScoreName.WISDOM), ScoreName.INTELLIGENCE, CasterType.FULL),
}
