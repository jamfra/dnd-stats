package com.dndstats.usecases.rest

import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.takeDamage
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.mockStore
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.test.assertIs
import kotlin.uuid.Uuid

class PreviewRestTest {

    private val store = mockStore()
    private val previewRest = PreviewRest(store)
    private val id = Uuid.random()

    @Test
    fun `previews short and long rests without saving`() {
        every { store.get(id) } returns ariaForPlay.takeDamage(HitPointAmount(8))

        val short =
            assertIs<PreviewRest.Output.Preview>(previewRest.execute(PreviewRest.Input(id, RestKind.SHORT, listOf(4))))
        assertEquals(8, short.summary.hitPointsAfter)
        assertEquals(1, short.summary.hitDiceSpent)

        val long = assertIs<PreviewRest.Output.Preview>(previewRest.execute(PreviewRest.Input(id, RestKind.LONG)))
        assertEquals(11, long.summary.hitPointsAfter)

        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `reports invalid rolls and no hit dice left`() {
        every { store.get(id) } returns ariaForPlay

        assertEquals(
            PreviewRest.Output.Invalid(listOf(RestInputError.RollOutOfRange(0, 1..10))),
            previewRest.execute(PreviewRest.Input(id, RestKind.SHORT, listOf(0))),
        )
        assertEquals(PreviewRest.Output.NoHitDiceLeft, previewRest.execute(PreviewRest.Input(id, RestKind.SHORT, listOf(1, 1))))
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(PreviewRest.Output.NotFound, previewRest.execute(PreviewRest.Input(id, RestKind.LONG)))
    }
}
