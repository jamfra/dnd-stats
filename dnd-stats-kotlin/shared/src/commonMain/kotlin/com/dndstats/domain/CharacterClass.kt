package com.dndstats.domain

enum class CasterType { FULL, HALF, PACT, NONE }

enum class CharacterClass(
    val displayName: String,
    val hitDie: Int,
    val savingThrows: List<ScoreName>,
    val spellcastingAbility: ScoreName? = null,
    val casterType: CasterType = CasterType.NONE,
) {
    BARBARIAN("Barbarian", 12, listOf(ScoreName.STRENGTH, ScoreName.CONSTITUTION)),
    BARD("Bard", 8, listOf(ScoreName.DEXTERITY, ScoreName.CHARISMA), ScoreName.CHARISMA, CasterType.FULL),
    CLERIC("Cleric", 8, listOf(ScoreName.WISDOM, ScoreName.CHARISMA), ScoreName.WISDOM, CasterType.FULL),
    DRUID("Druid", 8, listOf(ScoreName.INTELLIGENCE, ScoreName.WISDOM), ScoreName.WISDOM, CasterType.FULL),
    FIGHTER("Fighter", 10, listOf(ScoreName.STRENGTH, ScoreName.CONSTITUTION)),
    MONK("Monk", 8, listOf(ScoreName.STRENGTH, ScoreName.DEXTERITY)),
    PALADIN("Paladin", 10, listOf(ScoreName.WISDOM, ScoreName.CHARISMA), ScoreName.CHARISMA, CasterType.HALF),
    RANGER("Ranger", 10, listOf(ScoreName.STRENGTH, ScoreName.DEXTERITY), ScoreName.WISDOM, CasterType.HALF),
    ROGUE("Rogue", 8, listOf(ScoreName.DEXTERITY, ScoreName.INTELLIGENCE)),
    SORCERER("Sorcerer", 6, listOf(ScoreName.CONSTITUTION, ScoreName.CHARISMA), ScoreName.CHARISMA, CasterType.FULL),
    WARLOCK("Warlock", 8, listOf(ScoreName.WISDOM, ScoreName.CHARISMA), ScoreName.CHARISMA, CasterType.PACT),
    WIZARD("Wizard", 6, listOf(ScoreName.INTELLIGENCE, ScoreName.WISDOM), ScoreName.INTELLIGENCE, CasterType.FULL);

    companion object {
        fun from(value: String): CharacterClass? =
            entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true)
            }
    }
}
