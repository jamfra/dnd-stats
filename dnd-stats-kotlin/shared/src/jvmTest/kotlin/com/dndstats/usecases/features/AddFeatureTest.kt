package com.dndstats.usecases.features

import com.dndstats.usecases.actionSurgeInput
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.capturingUpdates
import com.dndstats.usecases.mockStore
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.test.assertIs
import kotlin.uuid.Uuid

class AddFeatureTest {

    private val store = mockStore()
    private val addFeature = AddFeature(store)
    private val id = Uuid.random()

    @Test
    fun `adds a valid feature with a new id`() {
        val saved = store.capturingUpdates(id, ariaForPlay)

        val output = assertIs<AddFeature.Output.Added>(addFeature.execute(AddFeature.Input(id, actionSurgeInput)))

        val feature = saved().features.single()
        assertEquals(output.featureId, feature.id)
        assertEquals("Action Surge", feature.name.value)
    }

    @Test
    fun `reports every invalid field without saving`() {
        val output = addFeature.execute(AddFeature.Input(id, actionSurgeInput.copy(name = "", fixedUses = 0)))

        assertEquals(
            AddFeature.Output.Invalid(listOf(FeatureInputError.NameRequired, FeatureInputError.FixedUsesOutOfRange(1..20))),
            output,
        )
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(AddFeature.Output.CharacterNotFound, addFeature.execute(AddFeature.Input(id, actionSurgeInput)))
    }
}
