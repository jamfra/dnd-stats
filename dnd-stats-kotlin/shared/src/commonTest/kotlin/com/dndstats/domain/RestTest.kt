package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class RestTest {

    private val fighter =
        Character(
            CharacterDetails(
                Name("Brakka"),
                Species("Dwarf"),
                CharacterClass.FIGHTER,
                Level(5),
                AbilityScores(AbilityScore(16), AbilityScore(12), AbilityScore(15), AbilityScore(10), AbilityScore(13), AbilityScore(8))
            )
        )
    private val surge =
        Feature(Uuid.random(), Name("Action Surge"), ActionCost.FREE, UsesFormula.Fixed(1), Recharge.SHORT_REST)
    private val indomitable =
        Feature(Uuid.random(), Name("Indomitable"), ActionCost.FREE, UsesFormula.Fixed(1), Recharge.LONG_REST)

    private fun shortRest(character: Character, vararg rolls: Int) = assertIs<Validated.Valid<Rest>>(
        character.shortRest(rolls.toList())
    ).value

    @Test
    fun `hit dice match the level and class`() {
        assertEquals(Die.D10, fighter.hitDie())
        assertEquals(5, fighter.remainingHitDice())
        assertFailsWith<IllegalArgumentException> { fighter.withPlayState(PlayState(vitality = Vitality(spentHitDice = 6))) }
    }

    @Test
    fun `each hit die heals the roll plus the constitution modifier`() {
        val hurt = fighter.takeDamage(HitPointAmount(30))

        val rest = shortRest(hurt, 6, 3)

        assertEquals(listOf(HitPoints(8), HitPoints(5)), rest.summary.hitDieHealing)
        assertEquals(hurt.currentHitPoints() + HitPoints(13), rest.character.currentHitPoints())
        assertEquals(2, rest.character.playState.vitality.spentHitDice)
    }

    @Test
    fun `a negative constitution never heals below 0 per die`() {
        val frail = Character(
            CharacterDetails(
                Name("Ilse"),
                Species("Human"),
                CharacterClass.WIZARD,
                Level(3),
                AbilityScores(AbilityScore(8), AbilityScore(14), AbilityScore(6), AbilityScore(16), AbilityScore(12), AbilityScore(10))
            )
        )
            .takeDamage(HitPointAmount(5))

        assertEquals(listOf(HitPoints(0), HitPoints(3)), shortRest(frail, 1, 5).summary.hitDieHealing)
    }

    @Test
    fun `short rest healing stops at max hit points`() {
        val rest = shortRest(fighter.takeDamage(HitPointAmount(3)), 10)

        assertEquals(fighter.maxHitPoints(), rest.character.currentHitPoints())
    }

    @Test
    fun `rolls outside the die and spending more dice than are left are rejected`() {
        assertEquals(
            Validated.Invalid(listOf(RestError.RollOutOfRange(0, 1..10), RestError.RollOutOfRange(2, 1..10))),
            fighter.shortRest(listOf(0, 5, 11)),
        )
        assertEquals(Validated.Invalid(listOf(RestError.NotEnoughHitDice(5))), fighter.shortRest(List(6) { 1 }))
    }

    @Test
    fun `a short rest recovers short rest features and pact slots and ends combat`() {
        val tired = fighter.addFeature(surge).addFeature(indomitable).useFeature(surge.id).used().useFeature(indomitable.id).used()
            .startCombat()

        val rest = shortRest(tired)

        assertEquals(emptyMap<Uuid, Int>() + (indomitable.id to 1), rest.character.playState.spentUses)
        assertEquals(listOf(surge), rest.summary.featuresRecovered)
        assertNull(rest.character.playState.combat)
        assertEquals(true, rest.summary.combatEnded)

        val warlock =
            Character(CharacterDetails(Name("Vex"), Species("Tiefling"), CharacterClass.WARLOCK, Level(3))).spendSlot(SpellLevel(2)).spent()
        assertEquals(listOf(SpellLevel(2)), shortRest(warlock).summary.slotsRecovered)
        val wizard =
            Character(CharacterDetails(Name("Ilse"), Species("Human"), CharacterClass.WIZARD, Level(3))).spendSlot(SpellLevel(1)).spent()
        assertEquals(slotsOf(1 to 1), shortRest(wizard).character.playState.spentSlots)
    }

    @Test
    fun `a long rest restores hit points, clears temp hp, recovers everything and lowers exhaustion`() {
        val worn = fighter.addFeature(surge).addFeature(indomitable).useFeature(indomitable.id).used()
            .takeDamage(HitPointAmount(20)).gainTemporaryHitPoints(HitPointAmount(4)).withExhaustion(ExhaustionLevel(2)).startCombat()

        val rest = worn.longRest()

        assertEquals(fighter.maxHitPoints(), rest.character.currentHitPoints())
        assertEquals(HitPoints(0), rest.character.temporaryHitPoints())
        assertEquals(emptyMap(), rest.character.playState.spentUses)
        assertEquals(listOf(indomitable), rest.summary.featuresRecovered)
        assertEquals(ExhaustionLevel(1), rest.character.playState.exhaustionLevel)
        assertNull(rest.character.playState.combat)
    }

    @Test
    fun `a long rest recovers half the hit dice rounded down, at least 1`() {
        val spentFive = shortRest(fighter, 1, 1, 1, 1, 1).character
        assertEquals(2, spentFive.longRest().summary.hitDiceRecovered)

        val level1 = Character(CharacterDetails(Name("Pip"), Species("Halfling"), CharacterClass.ROGUE, Level(1)))
        assertEquals(1, shortRest(level1, 1).character.longRest().summary.hitDiceRecovered)

        assertEquals(0, fighter.longRest().summary.hitDiceRecovered)
    }

    @Test
    fun `a long rest recovers every spell slot`() {
        val wizard = Character(CharacterDetails(Name("Ilse"), Species("Human"), CharacterClass.WIZARD, Level(3)))
            .spendSlot(SpellLevel(1)).spent().spendSlot(SpellLevel(2)).spent()

        val rest = wizard.longRest()

        assertEquals(emptyMap(), rest.character.playState.spentSlots)
        assertEquals(listOf(SpellLevel(1), SpellLevel(2)), rest.summary.slotsRecovered)
    }

    @Test
    fun `spent hit dice are clamped when the level drops`() {
        val spent = shortRest(fighter, 1, 1, 1, 1).character

        assertEquals(2, spent.withDetails(spent.details.copy(level = Level(2))).playState.vitality.spentHitDice)
    }
}
