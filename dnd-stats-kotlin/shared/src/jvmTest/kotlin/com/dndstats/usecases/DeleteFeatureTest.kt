package com.dndstats.usecases

import com.dndstats.domain.addFeature
import com.dndstats.domain.spendUse
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class DeleteFeatureTest {

    private val store = mockk<CharacterStore>()
    private val deleteFeature = DeleteFeature(store)
    private val id = Uuid.random()

    @Test
    fun `deletes the feature and its spent uses`() {
        val saved = store.capturingUpdates(id, checkNotNull(ariaForPlay.addFeature(actionSurge).spendUse(actionSurge)))

        assertEquals(DeleteFeature.Output.Deleted, deleteFeature.execute(DeleteFeature.Input(id, actionSurge.id)))
        assertTrue(saved().features.isEmpty())
        assertTrue(saved().playState.spentUses.isEmpty())
    }

    @Test
    fun `reports an unknown feature or character`() {
        every { store.get(id) } returns ariaForPlay
        assertEquals(DeleteFeature.Output.FeatureNotFound, deleteFeature.execute(DeleteFeature.Input(id, actionSurge.id)))

        every { store.get(id) } returns null
        assertEquals(DeleteFeature.Output.CharacterNotFound, deleteFeature.execute(DeleteFeature.Input(id, actionSurge.id)))
    }
}
