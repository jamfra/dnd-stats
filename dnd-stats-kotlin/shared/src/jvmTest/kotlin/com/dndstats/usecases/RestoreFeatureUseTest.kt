package com.dndstats.usecases

import com.dndstats.domain.PlayEvent
import com.dndstats.domain.addFeature
import com.dndstats.domain.snapshot
import com.dndstats.domain.spendUse
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class RestoreFeatureUseTest {

    private val store = mockk<CharacterStore>()
    private val restoreFeatureUse = RestoreFeatureUse(store, fixedClock)
    private val id = Uuid.random()

    @Test
    fun `restores one use`() {
        val saved = store.capturingUpdates(id, checkNotNull(ariaForPlay.addFeature(actionSurge).spendUse(actionSurge)))

        assertEquals(RestoreFeatureUse.Output.Restored, restoreFeatureUse.execute(RestoreFeatureUse.Input(id, actionSurge.id)))
        assertEquals(0, saved().playState.spent(actionSurge.id))
    }

    @Test
    fun `restoring at max changes nothing`() {
        val saved = store.capturingUpdates(id, ariaForPlay.addFeature(actionSurge))

        assertEquals(RestoreFeatureUse.Output.Restored, restoreFeatureUse.execute(RestoreFeatureUse.Input(id, actionSurge.id)))
        assertTrue(saved().playState.spentUses.isEmpty())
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
        val saved = store.capturingUpdates(id, ariaForPlay.addFeature(actionSurge))

        restoreFeatureUse.execute(RestoreFeatureUse.Input(id, actionSurge.id))

        assertEquals(PlayEvent.FeatureRestored("Action Surge"), saved.event)
        assertEquals(1_700_000_000_000, saved.logEntry.at)
        assertEquals(store.get(id)?.snapshot(), saved.logEntry.snapshot)
    }
}
