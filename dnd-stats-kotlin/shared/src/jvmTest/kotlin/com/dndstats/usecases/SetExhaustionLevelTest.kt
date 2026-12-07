package com.dndstats.usecases

import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class SetExhaustionLevelTest {

    private val store = mockk<CharacterStore>()
    private val setExhaustionLevel = SetExhaustionLevel(store)
    private val id = Uuid.random()

    @Test
    fun `sets the exhaustion level`() {
        val saved = store.capturingUpdates(id, ariaForPlay)

        assertEquals(SetExhaustionLevel.Output.Applied, setExhaustionLevel.execute(SetExhaustionLevel.Input(id, 3)))
        assertEquals(3, saved().playState.exhaustionLevel)
    }

    @Test
    fun `rejects a level outside 0 to 6`() {
        assertEquals(
            SetExhaustionLevel.Output.Invalid(listOf(ConditionInputError.ExhaustionOutOfRange(0..6))),
            setExhaustionLevel.execute(SetExhaustionLevel.Input(id, 7)),
        )
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(SetExhaustionLevel.Output.NotFound, setExhaustionLevel.execute(SetExhaustionLevel.Input(id, 1)))
    }
}
