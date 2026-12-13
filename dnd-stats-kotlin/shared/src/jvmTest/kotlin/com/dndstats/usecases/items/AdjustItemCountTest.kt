package com.dndstats.usecases.items

import com.dndstats.domain.Name
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Timestamp
import com.dndstats.domain.addItem
import com.dndstats.domain.itemCount
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.fixedClock
import com.dndstats.usecases.logEntry
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.potion
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class AdjustItemCountTest {

    private val store = mockStore()
    private val adjustItemCount = AdjustItemCount(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `adds and removes one within range`() {
        val saved = store.capturingUpdates(id, ariaForPlay.addItem(potion, count = 2))

        assertEquals(AdjustItemCount.Output.Adjusted, adjustItemCount.execute(AdjustItemCount.Input(id, potion.id, 1)))
        assertEquals(3, saved().itemCount(potion))

        adjustItemCount.execute(AdjustItemCount.Input(id, potion.id, -5))
        assertEquals(0, saved().itemCount(potion))
    }

    @Test
    fun `adjusting past the limit logs nothing`() {
        store.capturingUpdates(id, ariaForPlay.addItem(potion, count = 0))

        assertEquals(AdjustItemCount.Output.Adjusted, adjustItemCount.execute(AdjustItemCount.Input(id, potion.id, -1)))
        verify(exactly = 0) { store.record(any(), any(), any()) }
    }

    @Test
    fun `reports an unknown item or character`() {
        every { store.get(id) } returns ariaForPlay
        assertEquals(AdjustItemCount.Output.NotFound, adjustItemCount.execute(AdjustItemCount.Input(id, potion.id, 1)))

        every { store.get(id) } returns null
        assertEquals(AdjustItemCount.Output.NotFound, adjustItemCount.execute(AdjustItemCount.Input(id, potion.id, 1)))
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, ariaForPlay.addItem(potion, count = 2))

        adjustItemCount.execute(AdjustItemCount.Input(id, potion.id, 1))

        assertEquals(PlayEvent.ItemCountChanged(Name("Potion of healing"), 2, 3), saved.event)
        assertEquals(Timestamp(1_700_000_000_000), saved.logEntry.at)
        assertEquals(store.get(id)?.playState, saved.logEntry.snapshot)
    }
}
