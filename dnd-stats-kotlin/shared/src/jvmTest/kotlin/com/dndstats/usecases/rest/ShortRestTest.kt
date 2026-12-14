package com.dndstats.usecases.rest

import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.HitPoints
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Timestamp
import com.dndstats.domain.takeDamage
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.fixedClock
import com.dndstats.usecases.logEntry
import com.dndstats.usecases.mockStore
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.test.assertIs
import kotlin.uuid.Uuid

class ShortRestTest {

    private val store = mockStore()
    private val shortRest = ShortRest(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `spends hit dice, heals and saves in one update`() {
        val saved = store.capturingUpdates(id, ariaForPlay.takeDamage(HitPointAmount(8)))

        val output = assertIs<ShortRest.Output.Rested>(shortRest.execute(ShortRest.Input(id, listOf(6))))

        assertEquals(listOf(7), output.summary.hitDieHealing)
        assertEquals(3, output.summary.hitPointsBefore)
        assertEquals(10, output.summary.hitPointsAfter)
        assertEquals(1, saved().playState.vitality.spentHitDice)
        verify(exactly = 1) { store.record(id, any(), any()) }
    }

    @Test
    fun `rejects rolls outside the hit die`() {
        every { store.get(id) } returns ariaForPlay

        assertEquals(
            ShortRest.Output.Invalid(listOf(RestInputError.RollOutOfRange(0, 1..10))),
            shortRest.execute(ShortRest.Input(id, listOf(11))),
        )
    }

    @Test
    fun `reports no hit dice left`() {
        every { store.get(id) } returns ariaForPlay

        assertEquals(ShortRest.Output.NoHitDiceLeft, shortRest.execute(ShortRest.Input(id, listOf(1, 1))))
        verify(exactly = 0) { store.record(any(), any(), any()) }
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(ShortRest.Output.NotFound, shortRest.execute(ShortRest.Input(id)))
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, ariaForPlay.takeDamage(HitPointAmount(8)))

        shortRest.execute(ShortRest.Input(id, listOf(6)))

        assertEquals(PlayEvent.ShortRested(1, HitPoints(7)), saved.event)
        assertEquals(Timestamp(1_700_000_000_000), saved.logEntry.at)
        assertEquals(store.get(id)?.playState, saved.logEntry.snapshot)
    }
}
