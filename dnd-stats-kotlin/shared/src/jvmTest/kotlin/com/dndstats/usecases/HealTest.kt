package com.dndstats.usecases

import com.dndstats.domain.AbilityScores
import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.PlayState
import com.dndstats.domain.snapshot
import com.dndstats.domain.withPlayState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class HealTest {

    private val store = mockk<CharacterStore>()
    private val useCase = Heal(store, fixedClock)
    private val id = Uuid.random()
    private val aria = Character(CharacterDetails("Aria", "Human", CharacterClass.PALADIN, 1, AbilityScores(15, 8, 13, 10, 12, 14)))
        .withPlayState(PlayState(damageTaken = 4, temporaryHitPoints = 2))

    @Test
    fun `heals and saves`() {
        assertEquals(PlayState(damageTaken = 1, temporaryHitPoints = 2), applied(3)().playState)
    }

    @Test
    fun `rejects an amount below 1 without loading the character`() {
        assertEquals(
            Heal.Output.Invalid(listOf(HitPointInputError.NotPositive)),
            useCase.execute(Heal.Input(id, 0)),
        )
        verify(exactly = 0) { store.get(any()) }
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(Heal.Output.NotFound, useCase.execute(Heal.Input(id, 3)))
    }

    @Test
    fun `reports not found when the character is deleted before the update`() {
        every { store.get(id) } returns aria
        every { store.record(id, any(), any()) } returns false

        assertEquals(Heal.Output.NotFound, useCase.execute(Heal.Input(id, 3)))
    }

    private fun applied(amount: Int): Saved {
        val saved = store.capturingUpdates(id, aria)

        assertEquals(Heal.Output.Applied, useCase.execute(Heal.Input(id, amount)))
        return saved
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, aria)

        useCase.execute(Heal.Input(id, 3))

        assertEquals(PlayEvent.Healed(3), saved.event)
        assertEquals(1_700_000_000_000, saved.logEntry.at)
        assertEquals(store.get(id)?.snapshot(), saved.logEntry.snapshot)
    }
}
