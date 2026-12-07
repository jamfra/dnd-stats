package com.dndstats.usecases

import com.dndstats.domain.Condition
import com.dndstats.domain.addCondition
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class RemoveConditionTest {

    private val store = mockk<CharacterStore>()
    private val removeCondition = RemoveCondition(store)
    private val id = Uuid.random()

    @Test
    fun `removes an active condition`() {
        val saved = store.capturingUpdates(id, ariaForPlay.addCondition(Condition.POISONED).addCondition(Condition.PRONE))

        assertEquals(RemoveCondition.Output.Applied, removeCondition.execute(RemoveCondition.Input(id, "Poisoned")))
        assertEquals(setOf(Condition.PRONE), saved().playState.conditions)
    }

    @Test
    fun `removing an inactive condition still succeeds`() {
        val saved = store.capturingUpdates(id, ariaForPlay)

        assertEquals(RemoveCondition.Output.Applied, removeCondition.execute(RemoveCondition.Input(id, "Blinded")))
        assertEquals(emptySet<Condition>(), saved().playState.conditions)
    }

    @Test
    fun `rejects an unknown condition`() {
        assertEquals(
            RemoveCondition.Output.Invalid(listOf(ConditionInputError.UnknownCondition)),
            removeCondition.execute(RemoveCondition.Input(id, "")),
        )
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(RemoveCondition.Output.NotFound, removeCondition.execute(RemoveCondition.Input(id, "Poisoned")))
    }
}
