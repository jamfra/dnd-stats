package com.dndstats.usecases.features

import com.dndstats.usecases.AbilityOption
import com.dndstats.usecases.RechargeOption
import com.dndstats.usecases.UsesOption
import com.dndstats.usecases.actionSurgeInput
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.mockStore
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class PreviewFeatureTest {

    private val store = mockStore()
    private val previewFeature = PreviewFeature(store)
    private val id = Uuid.random()

    @Test
    fun `previews max uses for this character without saving`() {
        every { store.get(id) } returns ariaForPlay

        assertEquals(
            PreviewFeature.Output.Preview(2, RechargeOption.SHORT_REST),
            previewFeature.execute(PreviewFeature.Input(id, actionSurgeInput))
        )
        assertEquals(
            PreviewFeature.Output.Preview(2, RechargeOption.LONG_REST),
            previewFeature.execute(
                PreviewFeature.Input(
                    id,
                    actionSurgeInput.copy(
                        uses = UsesOption.ABILITY_MODIFIER,
                        ability = AbilityOption.CHARISMA,
                        recharge = RechargeOption.LONG_REST
                    )
                ),
            ),
        )
        assertEquals(
            PreviewFeature.Output.Preview(1, RechargeOption.SHORT_REST),
            previewFeature.execute(PreviewFeature.Input(id, actionSurgeInput.copy(uses = UsesOption.CHARACTER_LEVEL)))
        )
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `rejects invalid input`() {
        assertEquals(
            PreviewFeature.Output.Invalid(listOf(FeatureInputError.FixedUsesOutOfRange(1..20))),
            previewFeature.execute(PreviewFeature.Input(id, actionSurgeInput.copy(fixedUses = 0))),
        )
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(PreviewFeature.Output.CharacterNotFound, previewFeature.execute(PreviewFeature.Input(id, actionSurgeInput)))
    }
}
