package com.dndstats.usecases

import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.snapshot
import com.dndstats.domain.takeDamage
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.test.assertIs
import kotlin.uuid.Uuid

class LongRestTest {

    private val store = mockk<CharacterStore>()
    private val longRest = LongRest(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `restores hit points and saves`() {
        val saved = store.capturingUpdates(id, ariaForPlay.takeDamage(HitPointAmount(8)))

        val output = assertIs<LongRest.Output.Rested>(longRest.execute(LongRest.Input(id)))

        assertEquals(11, output.summary.hitPointsAfter)
        assertEquals(0, saved().playState.damageTaken)
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(LongRest.Output.NotFound, longRest.execute(LongRest.Input(id)))
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, ariaForPlay)

        longRest.execute(LongRest.Input(id))

        assertEquals(PlayEvent.LongRested, saved.event)
        assertEquals(1_700_000_000_000, saved.logEntry.at)
        assertEquals(store.get(id)?.snapshot(), saved.logEntry.snapshot)
    }
}
