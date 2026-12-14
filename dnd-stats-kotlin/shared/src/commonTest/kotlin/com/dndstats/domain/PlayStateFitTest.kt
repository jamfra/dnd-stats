package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class PlayStateFitTest {

    private val wizard =
        CharacterDetails(
            Name("Ilse"),
            Species("Human"),
            CharacterClass.WIZARD,
            Level(3),
            AbilityScores(AbilityScore(8), AbilityScore(14), AbilityScore(12), AbilityScore(16), AbilityScore(12), AbilityScore(10))
        )
    private val surge = Feature(
        Uuid.parse("00000000-0000-0000-0000-0000000000f1"),
        Name("Surge"),
        ActionCost.FREE,
        UsesFormula.Fixed(3),
        Recharge.SHORT_REST
    )

    @Test
    fun `play state that already fits is unchanged`() {
        val state =
            PlayState(
                vitality = Vitality(damageTaken = HitPoints(2), spentHitDice = 1),
                spentUses = mapOf(surge.id to 1),
                spentSlots = slotsOf(1 to 1),
            )

        assertEquals(state, state.fittedTo(wizard, listOf(surge), emptyList()))
    }

    @Test
    fun `everything spent is capped by what the build allows`() {
        val level1 = wizard.copy(level = Level(1), speed = Feet(20))
        val state = PlayState(
            vitality = Vitality(damageTaken = HitPoints(50), spentHitDice = 3),
            spentUses = mapOf(surge.id to 3),
            combat = Combat(feetMoved = Feet(30)),
            spentSlots = slotsOf(1 to 4, 2 to 2),
        )

        val fitted = state.fittedTo(level1, listOf(surge.copy(uses = UsesFormula.Fixed(2))), emptyList())

        assertEquals(maxHitPoints(level1), fitted.vitality.damageTaken)
        assertEquals(mapOf(surge.id to 2), fitted.spentUses)
        assertEquals(Feet(20), fitted.combat?.feetMoved)
        assertEquals(slotsOf(1 to 2), fitted.spentSlots)
        assertEquals(1, fitted.vitality.spentHitDice)
    }

    @Test
    fun `uses of features that are gone are dropped`() {
        assertEquals(emptyMap(), PlayState(spentUses = mapOf(surge.id to 1)).fittedTo(wizard, emptyList(), emptyList()).spentUses)
    }

    @Test
    fun `counts of items that are gone are dropped`() {
        val rope = Item(Uuid.random(), Name("Rope"))
        val state = PlayState(itemCounts = mapOf(rope.id to 2, Uuid.random() to 1))

        assertEquals(mapOf(rope.id to 2), state.fittedTo(wizard, emptyList(), listOf(rope)).itemCounts)
    }
}
