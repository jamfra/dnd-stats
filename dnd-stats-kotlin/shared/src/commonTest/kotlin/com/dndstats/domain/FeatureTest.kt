package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class FeatureTest {

    private val id = Uuid.parse("00000000-0000-0000-0000-0000000000f1")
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

    private fun draft(
        name: String = "Action Surge",
        actionCost: ActionCost = ActionCost.FREE,
        uses: UsesKind = UsesKind.FIXED,
        fixedUses: Int = 1,
        ability: ScoreName = ScoreName.STRENGTH,
        recharge: Recharge = Recharge.SHORT_REST,
    ) = FeatureDraft(name, actionCost, uses, fixedUses, ability, recharge)

    private fun feature(uses: UsesFormula) = Feature(id, Name("Feature"), ActionCost.ACTION, uses, Recharge.LONG_REST)

    @Test
    fun `a valid draft builds a trimmed feature`() {
        assertEquals(
            Validated.Valid(Feature(id, Name("Action Surge"), ActionCost.FREE, UsesFormula.Fixed(1), Recharge.SHORT_REST)),
            draft(name = "  Action Surge ").validate(id),
        )
        assertEquals(
            Validated.Valid(
                Feature(
                    id,
                    Name("Inspiration"),
                    ActionCost.BONUS_ACTION,
                    UsesFormula.AbilityModifier(ScoreName.CHARISMA),
                    Recharge.LONG_REST
                )
            ),
            draft(
                name = "Inspiration",
                actionCost = ActionCost.BONUS_ACTION,
                uses = UsesKind.ABILITY_MODIFIER,
                ability = ScoreName.CHARISMA,
                recharge = Recharge.LONG_REST,
            )
                .validate(id),
        )
    }

    @Test
    fun `validation collects every error`() {
        assertEquals(
            Validated.Invalid(listOf(FeatureError.InvalidName(NameError.Required), FeatureError.FixedUsesOutOfRange(1..20))),
            draft(name = " ", fixedUses = 0).validate(id),
        )
        assertEquals(Validated.Invalid(listOf(FeatureError.InvalidName(NameError.TooLong(50)))), draft(name = "x".repeat(51)).validate(id))
    }

    @Test
    fun `fixed uses out of range are rejected`() {
        assertEquals(Validated.Invalid(listOf(FeatureError.FixedUsesOutOfRange(1..20))), draft(fixedUses = 21).validate(id))
    }

    @Test
    fun `fixed uses only matter for the fixed formula`() {
        assertEquals(UsesFormula.CharacterLevel, validFeature(draft(uses = UsesKind.CHARACTER_LEVEL, fixedUses = 0)).uses)
        assertEquals(
            UsesFormula.AbilityModifier(ScoreName.WISDOM),
            validFeature(draft(uses = UsesKind.ABILITY_MODIFIER, fixedUses = 0, ability = ScoreName.WISDOM)).uses,
        )
    }

    private fun validFeature(draft: FeatureDraft): Feature = assertIs<Validated.Valid<Feature>>(draft.validate(id)).value

    @Test
    fun `fixed uses are between 1 and 20`() {
        assertEquals(UsesFormula.Fixed(20), UsesFormula.Fixed.parse(20))
        assertNull(UsesFormula.Fixed.parse(21))
        assertNull(UsesFormula.Fixed.parse(0))
        assertFailsWith<IllegalArgumentException> { UsesFormula.Fixed(0) }
    }

    @Test
    fun `max uses follow the formula and the build`() {
        assertEquals(3, fighter.maxUses(feature(UsesFormula.Fixed(3))))
        assertEquals(5, fighter.maxUses(feature(UsesFormula.CharacterLevel)))
        assertEquals(3, fighter.maxUses(feature(UsesFormula.AbilityModifier(ScoreName.STRENGTH))))
    }

    @Test
    fun `an ability modifier formula gives at least 1 use`() {
        assertEquals(1, fighter.maxUses(feature(UsesFormula.AbilityModifier(ScoreName.CHARISMA))))
        assertEquals(1, fighter.maxUses(feature(UsesFormula.AbilityModifier(ScoreName.INTELLIGENCE))))
    }

    @Test
    fun `spending stops at 0 and restoring stops at max`() {
        val surge = feature(UsesFormula.Fixed(2))
        val character = fighter.addFeature(surge)

        val once = character.useFeature(surge.id).used()
        val twice = once.useFeature(surge.id).used()
        assertEquals(0, twice.remainingUses(surge))
        assertEquals(FeatureUse.NoneLeft, twice.useFeature(surge.id))

        val restored = twice.restoreUse(surge.id).restored().restoreUse(surge.id).restored().restoreUse(surge.id).restored()
        assertEquals(2, restored.remainingUses(surge))
        assertEquals(emptyMap(), restored.playState.spentUses)
    }

    @Test
    fun `spent uses are clamped when the feature's max drops`() {
        val ki = feature(UsesFormula.Fixed(5))
        val spent = (1..4).fold(fighter.addFeature(ki)) { character, _ -> character.useFeature(ki.id).used() }

        val smaller = spent.replaceFeature(ki.copy(uses = UsesFormula.Fixed(2)))

        assertEquals(2, smaller.playState.spent(id))
        assertEquals(0, smaller.remainingUses(ki.copy(uses = UsesFormula.Fixed(2))))
    }

    @Test
    fun `spent uses are clamped when the character's max drops`() {
        val ki = feature(UsesFormula.CharacterLevel)
        val spent = (1..5).fold(fighter.addFeature(ki)) { character, _ -> character.useFeature(ki.id).used() }

        val levelledDown = spent.withDetails(spent.details.copy(level = Level(3)))

        assertEquals(3, levelledDown.playState.spent(id))
    }

    @Test
    fun `in combat, using a feature spends its turn slot`() {
        val surge = feature(UsesFormula.Fixed(2))
        val used = fighter.addFeature(surge).startCombat().useFeature(surge.id).used()

        assertEquals(true, used.playState.combat?.isUsed(TurnSlot.ACTION))
        assertEquals(1, used.playState.spent(id))
    }

    @Test
    fun `in combat, a spent turn slot stops the feature without spending a use`() {
        val surge = feature(UsesFormula.Fixed(2))
        val acted = fighter.addFeature(surge).startCombat().withSlot(TurnSlot.ACTION, true).changed()

        assertEquals(FeatureUse.SlotSpent, acted.useFeature(surge.id))
    }

    @Test
    fun `a feature with no uses left reports that before its turn slot`() {
        val surge = feature(UsesFormula.Fixed(1))
        val spent = fighter.addFeature(surge).startCombat().useFeature(surge.id).used()

        assertEquals(FeatureUse.NoneLeft, spent.useFeature(surge.id))
    }

    @Test
    fun `a feature the character does not have is not found`() {
        assertEquals(FeatureUse.NotFound, fighter.useFeature(id))
        assertEquals(FeatureRestore.NotFound, fighter.restoreUse(id))
    }

    @Test
    fun `deleting a feature drops its spent uses`() {
        val surge = feature(UsesFormula.Fixed(1))
        val spent = fighter.addFeature(surge).useFeature(surge.id).used()

        val removed = spent.removeFeature(id)

        assertEquals(emptyList(), removed.features)
        assertEquals(emptyMap(), removed.playState.spentUses)
    }

    @Test
    fun `spent uses must belong to a feature and stay within its max`() {
        assertFailsWith<IllegalArgumentException> { fighter.withPlayState(PlayState(spentUses = mapOf(id to 1))) }
        assertFailsWith<IllegalArgumentException> {
            fighter.addFeature(feature(UsesFormula.Fixed(1))).withPlayState(PlayState(spentUses = mapOf(id to 2)))
        }
    }
}
