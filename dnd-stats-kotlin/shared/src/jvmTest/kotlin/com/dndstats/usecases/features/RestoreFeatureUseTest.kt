package com.dndstats.usecases.features

import com.dndstats.domain.Name
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Timestamp
import com.dndstats.domain.addFeature
import com.dndstats.domain.useFeature
import com.dndstats.domain.used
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

class RestoreFeatureUseTest {

    private val store = mockStore()
    private val restoreFeatureUse = RestoreFeatureUse(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `restores one use`() {
        val saved = store.capturingUpdates(id, ariaForPlay.addFeature(actionSurge).useFeature(actionSurge.id).used())

        assertEquals(RestoreFeatureUse.Output.Restored, restoreFeatureUse.execute(RestoreFeatureUse.Input(id, actionSurge.id)))
        assertEquals(0, saved().playState.spent(actionSurge.id))
    }

    @Test
    fun `restoring at max changes nothing and logs nothing`() {
        store.capturingUpdates(id, ariaForPlay.addFeature(actionSurge))

        assertEquals(RestoreFeatureUse.Output.Restored, restoreFeatureUse.execute(RestoreFeatureUse.Input(id, actionSurge.id)))
        verify(exactly = 0) { store.record(any(), any(), any()) }
    }

    @Test
    fun `reports an unknown feature or character`() {
        every { store.get(id) } returns ariaForPlay
        assertEquals(RestoreFeatureUse.Output.NotFound, restoreFeatureUse.execute(RestoreFeatureUse.Input(id, actionSurge.id)))

        every { store.get(id) } returns null
        assertEquals(RestoreFeatureUse.Output.NotFound, restoreFeatureUse.execute(RestoreFeatureUse.Input(id, actionSurge.id)))
    }

    @Test
    fun `logs the change with the play state from before it`() {
        val saved = store.capturingUpdates(id, ariaForPlay.addFeature(actionSurge).useFeature(actionSurge.id).used())

        restoreFeatureUse.execute(RestoreFeatureUse.Input(id, actionSurge.id))

        assertEquals(PlayEvent.FeatureRestored(Name("Action Surge")), saved.event)
        assertEquals(Timestamp(1_700_000_000_000), saved.logEntry.at)
        assertEquals(store.get(id)?.playState, saved.logEntry.snapshot)
    }
}
