package com.dndstats.usecases.features

import com.dndstats.domain.ActionCost
import com.dndstats.domain.Name
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Timestamp
import com.dndstats.domain.TurnSlot
import com.dndstats.domain.addFeature
import com.dndstats.domain.changed
import com.dndstats.domain.startCombat
import com.dndstats.domain.useFeature
import com.dndstats.domain.used
import com.dndstats.domain.withSlot
import com.dndstats.usecases.actionSurge
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.fixedClock
import com.dndstats.usecases.logEntry
import com.dndstats.usecases.mockStore
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class UseFeatureTest {

    private val store = mockStore()
    private val useFeature = UseFeature(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `spends a use`() {
        val saved = store.capturingUpdates(id, ariaForPlay.addFeature(actionSurge))

        assertEquals(UseFeature.Output.Used, useFeature.execute(UseFeature.Input(id, actionSurge.id)))
        assertEquals(1, saved().playState.spent(actionSurge.id))
    }

    @Test
    fun `reports no uses left without saving`() {
        val spent =
            ariaForPlay.addFeature(actionSurge).useFeature(actionSurge.id).used().useFeature(actionSurge.id).used()
        every { store.get(id) } returns spent

        assertEquals(UseFeature.Output.NoUsesLeft, useFeature.execute(UseFeature.Input(id, actionSurge.id)))
        verify(exactly = 0) { store.record(any(), any(), any()) }
    }

    @Test
    fun `reports an unknown feature or character`() {
        every { store.get(id) } returns ariaForPlay
        assertEquals(UseFeature.Output.NotFound, useFeature.execute(UseFeature.Input(id, actionSurge.id)))

        every { store.get(id) } returns null
        assertEquals(UseFeature.Output.NotFound, useFeature.execute(UseFeature.Input(id, actionSurge.id)))
    }

    @Test
    fun `in combat, using a feature uses its turn slot`() {
        val secondWind = actionSurge.copy(actionCost = ActionCost.BONUS_ACTION)
        val saved = store.capturingUpdates(id, ariaForPlay.addFeature(secondWind).startCombat())

        assertEquals(UseFeature.Output.Used, useFeature.execute(UseFeature.Input(id, secondWind.id)))
        assertEquals(true, saved().playState.combat?.isUsed(TurnSlot.BONUS_ACTION))
        assertEquals(1, saved().playState.spent(secondWind.id))
    }

    @Test
    fun `in combat, a spent slot stops the feature from being used`() {
        val secondWind = actionSurge.copy(actionCost = ActionCost.BONUS_ACTION)
        every {
            store.get(id)
        } returns ariaForPlay.addFeature(secondWind).startCombat().withSlot(TurnSlot.BONUS_ACTION, true).changed()

        assertEquals(UseFeature.Output.SlotSpent, useFeature.execute(UseFeature.Input(id, secondWind.id)))
        verify(exactly = 0) { store.record(any(), any(), any()) }
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, ariaForPlay.addFeature(actionSurge))

        useFeature.execute(UseFeature.Input(id, actionSurge.id))

        assertEquals(PlayEvent.FeatureUsed(Name("Action Surge")), saved.event)
        assertEquals(Timestamp(1_700_000_000_000), saved.logEntry.at)
        assertEquals(store.get(id)?.playState, saved.logEntry.snapshot)
    }
}
