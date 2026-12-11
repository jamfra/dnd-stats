package com.dndstats.usecases.features

import com.dndstats.domain.addFeature
import com.dndstats.usecases.actionSurge
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.mockStore
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class GetFeatureTest {

    private val store = mockStore()
    private val getFeature = GetFeature(store)
    private val id = Uuid.random()

    @Test
    fun `finds a feature with its uses and the character's name`() {
        every { store.get(id) } returns ariaForPlay.addFeature(actionSurge)

        val found = getFeature.execute(GetFeature.Input(id, actionSurge.id)) as GetFeature.Output.Found

        assertEquals("Action Surge", found.feature.name)
        assertEquals(2, found.feature.maxUses)
        assertEquals("Aria", found.characterName)
    }

    @Test
    fun `reports an unknown feature or character`() {
        every { store.get(id) } returns ariaForPlay
        assertEquals(GetFeature.Output.FeatureNotFound, getFeature.execute(GetFeature.Input(id, actionSurge.id)))

        every { store.get(id) } returns null
        assertEquals(GetFeature.Output.CharacterNotFound, getFeature.execute(GetFeature.Input(id, actionSurge.id)))
    }
}
