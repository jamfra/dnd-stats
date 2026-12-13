package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterClassTest {

    @Test
    fun `has correct hit die and saving throws for all 12 classes`() {
        assertEquals(Die.D12, CharacterClass.BARBARIAN.hitDie)
        assertEquals(listOf(ScoreName.STRENGTH, ScoreName.CONSTITUTION), CharacterClass.BARBARIAN.savingThrows)

        assertEquals(Die.D8, CharacterClass.BARD.hitDie)
        assertEquals(listOf(ScoreName.DEXTERITY, ScoreName.CHARISMA), CharacterClass.BARD.savingThrows)

        assertEquals(Die.D8, CharacterClass.CLERIC.hitDie)
        assertEquals(listOf(ScoreName.WISDOM, ScoreName.CHARISMA), CharacterClass.CLERIC.savingThrows)

        assertEquals(Die.D8, CharacterClass.DRUID.hitDie)
        assertEquals(listOf(ScoreName.INTELLIGENCE, ScoreName.WISDOM), CharacterClass.DRUID.savingThrows)

        assertEquals(Die.D10, CharacterClass.FIGHTER.hitDie)
        assertEquals(listOf(ScoreName.STRENGTH, ScoreName.CONSTITUTION), CharacterClass.FIGHTER.savingThrows)

        assertEquals(Die.D8, CharacterClass.MONK.hitDie)
        assertEquals(listOf(ScoreName.STRENGTH, ScoreName.DEXTERITY), CharacterClass.MONK.savingThrows)

        assertEquals(Die.D10, CharacterClass.PALADIN.hitDie)
        assertEquals(listOf(ScoreName.WISDOM, ScoreName.CHARISMA), CharacterClass.PALADIN.savingThrows)

        assertEquals(Die.D10, CharacterClass.RANGER.hitDie)
        assertEquals(listOf(ScoreName.STRENGTH, ScoreName.DEXTERITY), CharacterClass.RANGER.savingThrows)

        assertEquals(Die.D8, CharacterClass.ROGUE.hitDie)
        assertEquals(listOf(ScoreName.DEXTERITY, ScoreName.INTELLIGENCE), CharacterClass.ROGUE.savingThrows)

        assertEquals(Die.D6, CharacterClass.SORCERER.hitDie)
        assertEquals(listOf(ScoreName.CONSTITUTION, ScoreName.CHARISMA), CharacterClass.SORCERER.savingThrows)

        assertEquals(Die.D8, CharacterClass.WARLOCK.hitDie)
        assertEquals(listOf(ScoreName.WISDOM, ScoreName.CHARISMA), CharacterClass.WARLOCK.savingThrows)

        assertEquals(Die.D6, CharacterClass.WIZARD.hitDie)
        assertEquals(listOf(ScoreName.INTELLIGENCE, ScoreName.WISDOM), CharacterClass.WIZARD.savingThrows)
    }
}
