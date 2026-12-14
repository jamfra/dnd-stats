package com.dndstats.usecases.character

import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Condition
import com.dndstats.domain.ExhaustionLevel
import com.dndstats.domain.HitPoints
import com.dndstats.domain.Level
import com.dndstats.domain.Name
import com.dndstats.domain.PlayState
import com.dndstats.domain.Species
import com.dndstats.domain.Vitality
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.StoredCharacter
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.play.exhaustionLevel
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class ListCharactersTest {

    private val store = mockStore()
    private val listCharacters = ListCharacters(store)

    @Test
    fun `returns empty list when store has no characters`() {
        every { store.getAll() } returns emptyList()

        val result = listCharacters.execute()

        assertTrue(result.characters.isEmpty())
    }

    @Test
    fun `returns characters in creation order with summary fields`() {
        val id1 = Uuid.random()
        val id2 = Uuid.random()
        val char1 = Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(1)))
        val char2 = Character(CharacterDetails(Name("Borin"), Species("Dwarf"), CharacterClass.FIGHTER, Level(5)))

        every { store.getAll() } returns listOf(
            StoredCharacter(id1, char1),
            StoredCharacter(id2, char2),
        )

        val result = listCharacters.execute()

        assertEquals(2, result.characters.size)
        assertEquals(
            ListCharacters.CharacterSummary(
                id = id1,
                name = "Aria",
                species = "Human",
                characterClass = ClassOption.PALADIN,
                level = 1,
                armourClass = 11,
                hitpoints = 12,
                currentHitpoints = 12,
            ),
            result.characters[0],
        )
        assertEquals(
            ListCharacters.CharacterSummary(
                id = id2,
                name = "Borin",
                species = "Dwarf",
                characterClass = ClassOption.FIGHTER,
                level = 5,
                armourClass = 11,
                hitpoints = 44,
                currentHitpoints = 44,
            ),
            result.characters[1],
        )
    }

    @Test
    fun `uses the armour class override when present`() {
        val armoured =
            Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(1), armourClassOverride = 18))
        every { store.getAll() } returns listOf(StoredCharacter(Uuid.random(), armoured))

        val result = listCharacters.execute()

        assertEquals(18, result.characters.single().armourClass)
    }

    @Test
    fun `shows current hit points after damage`() {
        val hurt = Character(
            CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(1))
        ).withPlayState(PlayState(vitality = Vitality(damageTaken = HitPoints(5))))
        every { store.getAll() } returns listOf(StoredCharacter(Uuid.random(), hurt))

        val summary = listCharacters.execute().characters.single()

        assertEquals(12, summary.hitpoints)
        assertEquals(7, summary.currentHitpoints)
    }

    @Test
    fun `shows active conditions`() {
        val poisoned = Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(1)))
            .withPlayState(PlayState(conditions = setOf(Condition.POISONED), exhaustionLevel = ExhaustionLevel(1)))
        every { store.getAll() } returns listOf(StoredCharacter(Uuid.random(), poisoned))

        assertEquals(listOf("Poisoned", "Exhaustion 1"), listCharacters.execute().characters.single().conditions)
    }
}
