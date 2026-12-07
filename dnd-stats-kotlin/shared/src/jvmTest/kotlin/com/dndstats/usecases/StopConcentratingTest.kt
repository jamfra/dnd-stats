package com.dndstats.usecases

import com.dndstats.domain.Concentration
import com.dndstats.domain.startConcentrating
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class StopConcentratingTest {

    private val store = mockk<CharacterStore>()
    private val stopConcentrating = StopConcentrating(store)
    private val id = Uuid.random()

    @Test
    fun `stops concentrating`() {
        val saved = store.capturingUpdates(id, ariaForPlay.startConcentrating(Concentration("Bless")))

        assertEquals(StopConcentrating.Output.Applied, stopConcentrating.execute(StopConcentrating.Input(id)))
        assertNull(saved().playState.concentration)
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(StopConcentrating.Output.NotFound, stopConcentrating.execute(StopConcentrating.Input(id)))
    }
}
