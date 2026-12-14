package com.dndstats.usecases.character

import com.dndstats.domain.AbilityScore
import com.dndstats.domain.AbilityScores
import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Level
import com.dndstats.domain.Name
import com.dndstats.domain.Species
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.validCharacterInput
import io.mockk.every
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class CreateCharacterTest {

    private val store = mockStore()
    private val createCharacter = CreateCharacter(store)

    @Test
    fun `saves the validated character including its armour class override`() {
        val captured = slot<Character>()
        every { store.save(capture(captured)) } returns Uuid.random()

        createCharacter.execute(
            CreateCharacter.Input(validCharacterInput.copy(name = " Aria ", armourClassOverride = 16))
        )

        assertEquals(
            Character(
                CharacterDetails(
                    Name("Aria"),
                    Species("Human"),
                    CharacterClass.PALADIN,
                    Level(1),
                    AbilityScores(
                        AbilityScore(15),
                        AbilityScore(8),
                        AbilityScore(13),
                        AbilityScore(10),
                        AbilityScore(12),
                        AbilityScore(14)
                    ),
                    16
                )
            ),
            captured.captured,
        )
    }

    @Test
    fun `returns the id from the store`() {
        val expectedId = Uuid.parse("05b86b6c-c349-496a-b94f-a6c3d801ebf5")
        every { store.save(any()) } returns expectedId

        val result = createCharacter.execute(CreateCharacter.Input(validCharacterInput))

        assertEquals(CreateCharacter.Output.Created(expectedId), result)
    }

    @Test
    fun `reports invalid input without saving`() {
        val result = createCharacter.execute(
            CreateCharacter.Input(validCharacterInput.copy(name = "", characterClass = null))
        )

        assertEquals(
            CreateCharacter.Output.Invalid(listOf(CharacterInputError.NameRequired, CharacterInputError.UnknownClass)),
            result,
        )
        verify(exactly = 0) { store.save(any()) }
    }
}
