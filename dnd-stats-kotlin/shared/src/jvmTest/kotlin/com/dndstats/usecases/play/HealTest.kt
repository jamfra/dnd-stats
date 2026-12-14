package com.dndstats.usecases.play

import com.dndstats.domain.AbilityScore
import com.dndstats.domain.AbilityScores
import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.HitPoints
import com.dndstats.domain.Level
import com.dndstats.domain.Name
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.PlayState
import com.dndstats.domain.Species
import com.dndstats.domain.Timestamp
import com.dndstats.domain.Vitality
import com.dndstats.usecases.Saved
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.fixedClock
import com.dndstats.usecases.logEntry
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.play
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class HealTest {

    private val store = mockStore()
    private val useCase = Heal(store, fixedClock)
    private val id = Uuid.random()
    private val aria = Character(
        CharacterDetails(
            Name("Aria"),
            Species("Human"),
            CharacterClass.PALADIN,
            Level(1),
            AbilityScores(AbilityScore(15), AbilityScore(8), AbilityScore(13), AbilityScore(10), AbilityScore(12), AbilityScore(14))
        )
    )
        .withPlayState(PlayState(vitality = Vitality(damageTaken = HitPoints(4), temporaryHitPoints = HitPoints(2))))

    @Test
    fun `heals and saves`() {
        assertEquals(PlayState(vitality = Vitality(damageTaken = HitPoints(1), temporaryHitPoints = HitPoints(2))), applied(3)().playState)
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

        assertEquals(PlayEvent.Healed(HitPoints(3)), saved.event)
        assertEquals(Timestamp(1_700_000_000_000), saved.logEntry.at)
        assertEquals(store.get(id)?.playState, saved.logEntry.snapshot)
    }

    @Test
    fun `logs the hit points actually restored`() {
        val saved = store.capturingUpdates(id, aria)

        useCase.execute(Heal.Input(id, 10))

        assertEquals(PlayEvent.Healed(HitPoints(4)), saved.event)
    }

    @Test
    fun `healing at full hit points logs nothing`() {
        store.capturingUpdates(id, aria.withPlayState(PlayState()))

        assertEquals(Heal.Output.Applied, useCase.execute(Heal.Input(id, 5)))
        verify(exactly = 0) { store.record(any(), any(), any()) }
    }
}
