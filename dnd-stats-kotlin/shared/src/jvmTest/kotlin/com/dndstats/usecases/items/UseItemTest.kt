package com.dndstats.usecases.items

import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.Item
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.TurnSlot
import com.dndstats.domain.addItem
import com.dndstats.domain.currentHitPoints
import com.dndstats.domain.snapshot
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
    private val hurt = ariaForPlay.addItem(potion).takeDamage(HitPointAmount(8))

    @Test
    fun `using a healing item heals by the given amount and counts it down`() {
        val saved = store.capturingUpdates(id, hurt)

        assertEquals(UseItem.Output.Used, useItem.execute(UseItem.Input(id, potion.id, healAmount = 6)))
        assertEquals(1, saved().items.single().count)
        assertEquals(hurt.currentHitPoints() + 6, saved().currentHitPoints())
    }

    @Test
    fun `using an item without healing just counts it down`() {
        val torch = Item(Uuid.random(), "Torch", 3, com.dndstats.domain.ActionCost.ACTION)
        val saved = store.capturingUpdates(id, ariaForPlay.addItem(torch))

        assertEquals(UseItem.Output.Used, useItem.execute(UseItem.Input(id, torch.id)))
        assertEquals(2, saved().items.single().count)
    }

    @Test
    fun `reports none left, not usable and a spent slot without saving`() {
        every { store.get(id) } returns ariaForPlay.addItem(potion.copy(count = 0))
        assertEquals(UseItem.Output.NoneLeft, useItem.execute(UseItem.Input(id, potion.id)))

        every { store.get(id) } returns ariaForPlay.addItem(potion.copy(actionCost = null))
        assertEquals(UseItem.Output.NotUsable, useItem.execute(UseItem.Input(id, potion.id)))

        every { store.get(id) } returns checkNotNull(ariaForPlay.addItem(potion).startCombat().withSlot(TurnSlot.ACTION, true))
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

        assertEquals(PlayEvent.ItemUsed("Potion of healing", 6), saved.event)
        assertEquals(1_700_000_000_000, saved.logEntry.at)
        assertEquals(store.get(id)?.snapshot(), saved.logEntry.snapshot)
    }
}
