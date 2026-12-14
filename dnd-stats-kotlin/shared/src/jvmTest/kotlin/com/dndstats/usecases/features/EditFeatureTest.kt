package com.dndstats.usecases.features

import com.dndstats.domain.UsesFormula
import com.dndstats.domain.addFeature
import com.dndstats.domain.useFeature
import com.dndstats.domain.used
import com.dndstats.usecases.actionSurge
import com.dndstats.usecases.actionSurgeInput
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.mockStore
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class EditFeatureTest {

    private val store = mockStore()
    private val editFeature = EditFeature(store)
    private val id = Uuid.random()

    @Test
    fun `replaces the feature and clamps its spent uses`() {
        val spentTwice =
            ariaForPlay.addFeature(actionSurge).useFeature(actionSurge.id).used().useFeature(actionSurge.id).used()
        val saved = store.capturingUpdates(id, spentTwice)

        val output = editFeature.execute(EditFeature.Input(id, actionSurge.id, actionSurgeInput.copy(name = "Surge", fixedUses = 1)))

        assertEquals(EditFeature.Output.Edited, output)
        assertEquals("Surge", saved().features.single().name.value)
        assertEquals(UsesFormula.Fixed(1), saved().features.single().uses)
        assertEquals(1, saved().playState.spent(actionSurge.id))
    }

    @Test
    fun `rejects invalid input`() {
        assertEquals(
            EditFeature.Output.Invalid(listOf(FeatureInputError.NameRequired)),
            editFeature.execute(EditFeature.Input(id, actionSurge.id, actionSurgeInput.copy(name = " "))),
        )
    }

    @Test
    fun `reports an unknown feature or character`() {
        every { store.get(id) } returns ariaForPlay
        assertEquals(EditFeature.Output.FeatureNotFound, editFeature.execute(EditFeature.Input(id, actionSurge.id, actionSurgeInput)))

        every { store.get(id) } returns null
        assertEquals(EditFeature.Output.CharacterNotFound, editFeature.execute(EditFeature.Input(id, actionSurge.id, actionSurgeInput)))
    }
}
