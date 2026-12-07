package com.dndstats.usecases

import com.dndstats.domain.addFeature
import com.dndstats.domain.spendUse
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class UseFeatureTest {

    private val store = mockk<CharacterStore>()
    private val useFeature = UseFeature(store)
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
            checkNotNull(checkNotNull(ariaForPlay.addFeature(actionSurge).spendUse(actionSurge)).spendUse(actionSurge))
        every { store.get(id) } returns spent

        assertEquals(UseFeature.Output.NoUsesLeft, useFeature.execute(UseFeature.Input(id, actionSurge.id)))
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `reports an unknown feature or character`() {
        every { store.get(id) } returns ariaForPlay
        assertEquals(UseFeature.Output.NotFound, useFeature.execute(UseFeature.Input(id, actionSurge.id)))

        every { store.get(id) } returns null
        assertEquals(UseFeature.Output.NotFound, useFeature.execute(UseFeature.Input(id, actionSurge.id)))
    }
}
