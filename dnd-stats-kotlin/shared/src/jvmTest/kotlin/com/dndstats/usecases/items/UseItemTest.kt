package com.dndstats.usecases.items

import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.HitPoints
import com.dndstats.domain.Item
import com.dndstats.domain.Name
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Timestamp
import com.dndstats.domain.TurnSlot
import com.dndstats.domain.addItem
import com.dndstats.domain.changed
import com.dndstats.domain.currentHitPoints
import com.dndstats.domain.itemCount
import com.dndstats.domain.startCombat
import com.dndstats.domain.takeDamage
import com.dndstats.domain.withSlot
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.fixedClock
import com.dndstats.usecases.logEntry
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.play.HitPointInputError
import com.dndstats.usecases.potion
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class UseItemTest {

    private val store = mockStore()
    private val useItem = UseItem(store, fixedClock)
    private val id = Uuid.random()
    private val hurt = ariaForPlay.addItem(potion, count = 2).takeDamage(HitPointAmount(8))

    @Test
    fun `using a healing item heals by the given amount and counts it down`() {
        val saved = store.capturingUpdates(id, hurt)

        assertEquals(UseItem.Output.Used, useItem.execute(UseItem.Input(id, potion.id, healAmount = 6)))
        assertEquals(1, saved().itemCount(potion))
        assertEquals(hurt.currentHitPoints() + HitPoints(6), saved().currentHitPoints())
    }

    @Test
    fun `using an item without healing just counts it down`() {
        val torch = Item(Uuid.random(), Name("Torch"), com.dndstats.domain.ActionCost.ACTION)
        val saved = store.capturingUpdates(id, ariaForPlay.addItem(torch, count = 3))

        assertEquals(UseItem.Output.Used, useItem.execute(UseItem.Input(id, torch.id)))
        assertEquals(2, saved().itemCount(torch))
    }

    @Test
    fun `reports none left, not usable and a spent slot without saving`() {
        every { store.get(id) } returns ariaForPlay.addItem(potion, count = 0)
        assertEquals(UseItem.Output.NoneLeft, useItem.execute(UseItem.Input(id, potion.id)))

        every { store.get(id) } returns ariaForPlay.addItem(potion.copy(actionCost = null), count = 2)
        assertEquals(UseItem.Output.NotUsable, useItem.execute(UseItem.Input(id, potion.id)))

        val actionUsed = ariaForPlay.addItem(potion, count = 2).startCombat().withSlot(TurnSlot.ACTION, true).changed()
        every { store.get(id) } returns actionUsed
        assertEquals(UseItem.Output.SlotSpent, useItem.execute(UseItem.Input(id, potion.id)))

        verify(exactly = 0) { store.record(any(), any(), any()) }
    }

    @Test
    fun `rejects a heal amount below 1`() {
        assertEquals(
            UseItem.Output.Invalid(listOf(HitPointInputError.NotPositive)),
            useItem.execute(UseItem.Input(id, potion.id, healAmount = 0)),
        )
    }

    @Test
    fun `reports an unknown item or character`() {
        every { store.get(id) } returns ariaForPlay
        assertEquals(UseItem.Output.NotFound, useItem.execute(UseItem.Input(id, potion.id)))

        every { store.get(id) } returns null
        assertEquals(UseItem.Output.NotFound, useItem.execute(UseItem.Input(id, potion.id)))
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, hurt)

        useItem.execute(UseItem.Input(id, potion.id, healAmount = 6))

        assertEquals(PlayEvent.ItemUsed(Name("Potion of healing"), HitPoints(6)), saved.event)
        assertEquals(Timestamp(1_700_000_000_000), saved.logEntry.at)
        assertEquals(store.get(id)?.playState, saved.logEntry.snapshot)
    }
}
