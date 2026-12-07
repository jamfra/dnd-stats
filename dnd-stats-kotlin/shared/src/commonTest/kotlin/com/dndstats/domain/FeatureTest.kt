package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class FeatureTest {

    private val id = Uuid.parse("00000000-0000-0000-0000-0000000000f1")
    private val fighter =
        Character(CharacterDetails("Brakka", "Dwarf", CharacterClass.FIGHTER, 5, AbilityScores(16, 12, 15, 10, 13, 8)))

    private fun draft(
        name: String = "Action Surge",
        actionCost: String = "Free",
        uses: String = "Fixed",
        fixedUses: Int = 1,
        ability: String = "",
        recharge: String = "Short rest",
    ) = FeatureDraft(name, actionCost, uses, fixedUses, ability, recharge)

    private fun feature(uses: UsesFormula) = Feature(id, "Feature", ActionCost.ACTION, uses, Recharge.LONG_REST)

    @Test
    fun `a valid draft builds a trimmed feature`() {
        assertEquals(
            Validated.Valid(Feature(id, "Action Surge", ActionCost.FREE, UsesFormula.Fixed(1), Recharge.SHORT_REST)),
            draft(name = "  Action Surge ").validate(id),
        )
        assertEquals(
            Validated.Valid(
                Feature(id, "Inspiration", ActionCost.BONUS_ACTION, UsesFormula.AbilityModifier(ScoreName.CHARISMA), Recharge.LONG_REST)
            ),
            draft(
                name = "Inspiration",
                actionCost = "Bonus action",
                uses = "Ability modifier",
                ability = "Charisma",
                recharge = "Long rest"
            )
                .validate(id),
        )
    }

    @Test
    fun `validation collects every error`() {
        assertEquals(
            Validated.Invalid(
                listOf(
                    FeatureError.NameRequired,
                    FeatureError.UnknownActionCost,
                    FeatureError.FixedUsesOutOfRange(1..20),
                    FeatureError.UnknownRecharge
                ),
            ),
            draft(name = " ", actionCost = "Sometimes", fixedUses = 0, recharge = "Dawn").validate(id),
        )
        assertEquals(
            Validated.Invalid(listOf(FeatureError.NameTooLong(50), FeatureError.UnknownUses)),
            draft(name = "x".repeat(51), uses = "Lots").validate(id),
        )
        assertEquals(
            Validated.Invalid(listOf(FeatureError.UnknownAbility)),
            draft(uses = "Ability modifier", ability = "Luck").validate(id),
        )
    }

    @Test
    fun `fixed uses are between 1 and 20`() {
        assertEquals(Validated.Invalid(listOf(FeatureError.FixedUsesOutOfRange(1..20))), draft(fixedUses = 21).validate(id))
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

        val once = checkNotNull(character.spendUse(surge))
        val twice = checkNotNull(once.spendUse(surge))
        assertEquals(0, twice.remainingUses(surge))
        assertNull(twice.spendUse(surge))

        val restored = twice.restoreUse(surge).restoreUse(surge).restoreUse(surge)
        assertEquals(2, restored.remainingUses(surge))
        assertEquals(emptyMap(), restored.playState.spentUses)
    }

    @Test
    fun `spent uses are clamped when the feature's max drops`() {
        val ki = feature(UsesFormula.Fixed(5))
        val spent = (1..4).fold(fighter.addFeature(ki)) { character, _ -> checkNotNull(character.spendUse(ki)) }

        val smaller = spent.replaceFeature(ki.copy(uses = UsesFormula.Fixed(2)))

        assertEquals(2, smaller.playState.spent(id))
        assertEquals(0, smaller.remainingUses(ki.copy(uses = UsesFormula.Fixed(2))))
    }

    @Test
    fun `spent uses are clamped when the character's max drops`() {
        val ki = feature(UsesFormula.CharacterLevel)
        val spent = (1..5).fold(fighter.addFeature(ki)) { character, _ -> checkNotNull(character.spendUse(ki)) }

        val levelledDown = spent.withDetails(spent.details().copy(level = 3))

        assertEquals(3, levelledDown.playState.spent(id))
    }

    @Test
    fun `deleting a feature drops its spent uses`() {
        val surge = feature(UsesFormula.Fixed(1))
        val spent = checkNotNull(fighter.addFeature(surge).spendUse(surge))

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
