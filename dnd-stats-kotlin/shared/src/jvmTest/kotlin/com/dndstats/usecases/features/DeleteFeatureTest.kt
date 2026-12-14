package com.dndstats.usecases.features

import com.dndstats.domain.addFeature
import com.dndstats.domain.useFeature
import com.dndstats.domain.used
import com.dndstats.usecases.actionSurge
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.mockStore
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class DeleteFeatureTest {

    private val store = mockStore()
    private val deleteFeature = DeleteFeature(store)
    private val id = Uuid.random()

    @Test
    fun `deletes the feature and its spent uses`() {
        val saved = store.capturingUpdates(id, ariaForPlay.addFeature(actionSurge).useFeature(actionSurge.id).used())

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
