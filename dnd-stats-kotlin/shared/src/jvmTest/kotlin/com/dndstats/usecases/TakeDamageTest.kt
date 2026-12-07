package com.dndstats.usecases

import com.dndstats.domain.AbilityScores
import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.PlayState
import com.dndstats.domain.withPlayState
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class TakeDamageTest {

    private val store = mockk<CharacterStore>()
    private val useCase = TakeDamage(store)
    private val id = Uuid.random()
    private val aria = Character(CharacterDetails("Aria", "Human", CharacterClass.PALADIN, 1, AbilityScores(15, 8, 13, 10, 12, 14)))
        .withPlayState(PlayState(damageTaken = 4, temporaryHitPoints = 2))

    @Test
    fun `applies damage to temporary hit points first and saves`() {
        assertEquals(PlayState(damageTaken = 5, temporaryHitPoints = 0), applied(3).playState)
    }

    @Test
    fun `rejects an amount below 1 without loading the character`() {
        assertEquals(
            TakeDamage.Output.Invalid(listOf(HitPointInputError.NotPositive)),
            useCase.execute(TakeDamage.Input(id, 0)),
        )
        verify(exactly = 0) { store.get(any()) }
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(TakeDamage.Output.NotFound, useCase.execute(TakeDamage.Input(id, 3)))
    }

    @Test
    fun `reports not found when the character is deleted before the update`() {
        every { store.get(id) } returns aria
        every { store.update(id, any()) } returns false

        assertEquals(TakeDamage.Output.NotFound, useCase.execute(TakeDamage.Input(id, 3)))
    }

    private fun applied(amount: Int): Character {
        val saved = slot<Character>()
        every { store.get(id) } returns aria
        every { store.update(id, capture(saved)) } returns true

        assertEquals(TakeDamage.Output.Applied, useCase.execute(TakeDamage.Input(id, amount)))
        return saved.captured
    }
}
