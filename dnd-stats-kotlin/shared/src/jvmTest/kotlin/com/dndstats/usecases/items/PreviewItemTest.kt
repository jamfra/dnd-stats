package com.dndstats.usecases.items

import com.dndstats.usecases.potionInput
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PreviewItemTest {

    private val previewItem = PreviewItem()

    @Test
    fun `previews the healing and its average`() {
        assertEquals(PreviewItem.Output.Preview("2d4 + 2", 7), previewItem.execute(PreviewItem.Input(potionInput)))
        assertEquals(PreviewItem.Output.Preview(null, null), previewItem.execute(PreviewItem.Input(ItemInput("Rope", 1))))
    }

    @Test
    fun `rejects invalid input`() {
        assertEquals(
            PreviewItem.Output.Invalid(listOf(ItemInputError.HealingBonusOutOfRange(0..20))),
            previewItem.execute(PreviewItem.Input(potionInput.copy(healingBonus = 30))),
        )
    }
}
