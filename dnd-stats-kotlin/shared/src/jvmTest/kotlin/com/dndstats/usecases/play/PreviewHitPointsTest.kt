package com.dndstats.usecases.play

import com.dndstats.domain.AbilityScore
import com.dndstats.domain.AbilityScores
import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.Level
import com.dndstats.domain.Name
import com.dndstats.domain.Species
import com.dndstats.domain.gainTemporaryHitPoints
import com.dndstats.domain.takeDamage
import com.dndstats.usecases.change
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.play.PreviewHitPoints.HitPoints
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class PreviewHitPointsTest {

    private val store = mockStore()
    private val previewHitPoints = PreviewHitPoints(store)
    private val id = Uuid.random()
    private val aria = Character(
        CharacterDetails(
            Name("Aria"),
            Species("Human"),
            CharacterClass.PALADIN,
            Level(1),
            AbilityScores(AbilityScore(15), AbilityScore(8), AbilityScore(13), AbilityScore(10), AbilityScore(12), AbilityScore(14))
        )
    )
        .takeDamage(HitPointAmount(4))
        .gainTemporaryHitPoints(HitPointAmount(2))

    private fun preview(change: HitPointChange, amount: Int): PreviewHitPoints.Output {
        every { store.get(id) } returns aria
        return previewHitPoints.execute(PreviewHitPoints.Input(id, change, amount))
    }

    @Test
    fun `previews damage, healing and temporary hit points without saving`() {
        val before = HitPoints(current = 7, max = 11, temporary = 2)

        assertEquals(
            PreviewHitPoints.Output.Preview(before, HitPoints(current = 4, max = 11, temporary = 0)),
            preview(HitPointChange.DAMAGE, 5),
        )
        assertEquals(
            PreviewHitPoints.Output.Preview(before, HitPoints(current = 11, max = 11, temporary = 2)),
            preview(HitPointChange.HEALING, 20),
        )
        assertEquals(
            PreviewHitPoints.Output.Preview(before, HitPoints(current = 7, max = 11, temporary = 5)),
            preview(HitPointChange.TEMPORARY_HIT_POINTS, 5),
        )
        verify(exactly = 0) { store.update(any(), any()) }
    }

    @Test
    fun `rejects an amount below 1`() {
        assertEquals(PreviewHitPoints.Output.Invalid(listOf(HitPointInputError.NotPositive)), preview(HitPointChange.DAMAGE, 0))
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(PreviewHitPoints.Output.NotFound, previewHitPoints.execute(PreviewHitPoints.Input(id, HitPointChange.HEALING, 2)))
    }
}
