package com.dndstats.usecases.character

import com.dndstats.usecases.AbilityOption
import com.dndstats.usecases.ClassOption
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PreviewCharacterTest {

    private val previewCharacter = PreviewCharacter()

    private val brakka = CharacterInput(
        name = "Brakka",
        species = "Dwarf",
        characterClass = ClassOption.FIGHTER,
        level = 5,
        abilityScores = CharacterInput.AbilityScoreInput(16, 12, 15, 10, 13, 8),
    )

    private fun preview(input: CharacterInput) = previewCharacter.execute(PreviewCharacter.Input(input))

    private fun CharacterInput.withScores(dexterity: Int = 12, constitution: Int = 15) =
        copy(abilityScores = abilityScores.copy(dexterity = dexterity, constitution = constitution))

    @Test
    fun `previews every derived value for valid input`() {
        val result = preview(brakka)

        assertEquals(
            PreviewCharacter.Output(
                modifiers = mapOf(
                    "strength" to 3,
                    "dexterity" to 1,
                    "constitution" to 2,
                    "intelligence" to 0,
                    "wisdom" to 1,
                    "charisma" to -1,
                ),
                calculatedArmourClass = 11,
                armourClass = 11,
                hitpoints = 44,
                proficiencyBonus = 3,
                hitDie = 10,
                savingThrowProficiencies = listOf(AbilityOption.STRENGTH, AbilityOption.CONSTITUTION),
                errors = emptyList(),
            ),
            result,
        )
    }

    @Test
    fun `uses the override as armour class but still shows the calculated value`() {
        val result = preview(brakka.copy(armourClassOverride = 18))

        assertEquals(18, result.armourClass)
        assertEquals(11, result.calculatedArmourClass)
    }

    @Test
    fun `still previews stats when the name is blank`() {
        val result = preview(brakka.copy(name = " "))

        assertEquals(44, result.hitpoints)
        assertEquals(listOf(CharacterInputError.NameRequired), result.errors)
    }

    @Test
    fun `leaves class-dependent values empty for an unknown class`() {
        val result = preview(brakka.copy(characterClass = null))

        assertNull(result.hitpoints)
        assertNull(result.hitDie)
        assertEquals(emptyList<AbilityOption>(), result.savingThrowProficiencies)
        assertEquals(3, result.proficiencyBonus)
        assertEquals(11, result.calculatedArmourClass)
        assertEquals(listOf(CharacterInputError.UnknownClass), result.errors)
    }

    @Test
    fun `leaves armour class empty when dexterity is out of range`() {
        val result = preview(brakka.withScores(dexterity = 0))

        assertNull(result.modifiers["dexterity"])
        assertEquals(3, result.modifiers["strength"])
        assertNull(result.calculatedArmourClass)
        assertNull(result.armourClass)
        assertEquals(listOf(CharacterInputError.AbilityScoreOutOfRange("dexterity", 1..30)), result.errors)
    }

    @Test
    fun `leaves hit points empty when constitution is out of range`() {
        val result = preview(brakka.withScores(constitution = 31))

        assertNull(result.hitpoints)
        assertEquals(10, result.hitDie)
    }

    @Test
    fun `leaves level-dependent values empty when the level is out of range`() {
        val result = preview(brakka.copy(level = 0))

        assertNull(result.proficiencyBonus)
        assertNull(result.hitpoints)
        assertEquals(listOf(CharacterInputError.LevelOutOfRange(1..20)), result.errors)
    }

    @Test
    fun `falls back to the calculated armour class when the override is out of range`() {
        val result = preview(brakka.copy(armourClassOverride = 40))

        assertEquals(11, result.armourClass)
        assertEquals(listOf(CharacterInputError.ArmourClassOverrideOutOfRange(1..30)), result.errors)
    }
}
