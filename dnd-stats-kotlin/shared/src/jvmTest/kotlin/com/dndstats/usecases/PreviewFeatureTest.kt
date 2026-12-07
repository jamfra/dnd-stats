package com.dndstats.usecases

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class PreviewFeatureTest {

    private val store = mockk<CharacterStore>()
    private val previewFeature = PreviewFeature(store)
    private val id = Uuid.random()

    @Test
    fun `previews max uses for this character without saving`() {
        every { store.get(id) } returns ariaForPlay

        assertEquals(PreviewFeature.Output.Preview(2, "Short rest"), previewFeature.execute(PreviewFeature.Input(id, actionSurgeInput)))
        assertEquals(
            PreviewFeature.Output.Preview(2, "Long rest"),
            previewFeature.execute(
                PreviewFeature.Input(id, actionSurgeInput.copy(uses = "Ability modifier", ability = "Charisma", recharge = "Long rest")),
            ),
        )
        assertEquals(
            PreviewFeature.Output.Preview(1, "Short rest"),
            previewFeature.execute(PreviewFeature.Input(id, actionSurgeInput.copy(uses = "Level")))
        )
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `rejects invalid input`() {
        assertEquals(
            PreviewFeature.Output.Invalid(listOf(FeatureInputError.UnknownAbility)),
            previewFeature.execute(PreviewFeature.Input(id, actionSurgeInput.copy(uses = "Ability modifier", ability = ""))),
        )
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(PreviewFeature.Output.CharacterNotFound, previewFeature.execute(PreviewFeature.Input(id, actionSurgeInput)))
    }
}
