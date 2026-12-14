package com.dndstats.usecases.character

import com.dndstats.domain.AbilityScore
import com.dndstats.domain.AbilityScores
import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.DamageType
import com.dndstats.domain.Dice
import com.dndstats.domain.Die
import com.dndstats.domain.Level
import com.dndstats.domain.Name
import com.dndstats.domain.Species
import com.dndstats.domain.Weapon
import com.dndstats.domain.WeaponAbility
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.mockStore
import io.mockk.every
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class EditCharacterTest {

    private val store = mockStore()
    private val editCharacter = EditCharacter(store)
    private val characterId = Uuid.random()

    private val longsword = Weapon(
        id = Uuid.random(),
        name = Name("Longsword"),
        damageDice = Dice(1, Die.D8),
        damageType = DamageType.SLASHING,
        ability = WeaponAbility.STRENGTH,
        magicBonus = 0,
        proficient = true,
    )

    private val existing = Character(
        CharacterDetails(Name("Aria"), Species("Elf"), CharacterClass.PALADIN, Level(1)),
        weapons = listOf(longsword)
    )

    private val validInput = EditCharacter.Input(
        id = characterId,
        character = CharacterInput(
            name = "Aria the Valiant",
            species = "Elf",
            characterClass = ClassOption.PALADIN,
            level = 5,
            abilityScores = CharacterInput.AbilityScoreInput(16, 14, 14, 10, 12, 16),
            armourClassOverride = 18,
        ),
    )

    init {
        every { store.get(characterId) } returns existing
    }

    @Test
    fun `calls update on store with the updated character keeping its weapons`() {
        val captured = slot<Character>()
        every { store.update(characterId, capture(captured)) } returns true

        assertEquals(EditCharacter.Output.Edited, editCharacter.execute(validInput))
        assertEquals(
            Character(
                CharacterDetails(
                    Name("Aria the Valiant"),
                    Species("Elf"),
                    CharacterClass.PALADIN,
                    Level(5),
                    AbilityScores(
                        AbilityScore(16),
                        AbilityScore(14),
                        AbilityScore(14),
                        AbilityScore(10),
                        AbilityScore(12),
                        AbilityScore(16)
                    ),
                    18
                ),
                weapons = listOf(longsword),
                buildVersion = existing.buildVersion + 1,
            ),
            captured.captured,
        )
    }

    @Test
    fun `reports a character that cannot be loaded`() {
        every { store.get(characterId) } returns null

        assertEquals(EditCharacter.Output.NotFound, editCharacter.execute(validInput))
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `reports not found when the character is deleted before the update`() {
        every { store.update(any(), any()) } returns false

        assertEquals(EditCharacter.Output.NotFound, editCharacter.execute(validInput))
    }

    @Test
    fun `reports invalid input without touching the store`() {
        val result = editCharacter.execute(
            validInput.copy(character = validInput.character.copy(level = 0, armourClassOverride = 31))
        )

        assertEquals(
            EditCharacter.Output.Invalid(
                listOf(
                    CharacterInputError.LevelOutOfRange(1..20),
                    CharacterInputError.ArmourClassOverrideOutOfRange(1..30)
                ),
            ),
            result,
        )
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `allows null armour class override`() {
        every { store.update(any(), any()) } returns true

        val result = editCharacter.execute(
            validInput.copy(character = validInput.character.copy(armourClassOverride = null))
        )

        assertEquals(EditCharacter.Output.Edited, result)
    }
}
