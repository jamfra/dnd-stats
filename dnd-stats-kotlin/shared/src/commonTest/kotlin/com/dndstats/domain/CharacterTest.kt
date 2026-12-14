package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CharacterTest {

    private val ariaScores =
        AbilityScores(AbilityScore(15), AbilityScore(8), AbilityScore(13), AbilityScore(10), AbilityScore(12), AbilityScore(14))
    private val aria =
        Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(1), ariaScores))

    @Test
    fun `has name`() = assertEquals("Aria", aria.details.name.value)

    @Test
    fun `has species`() = assertEquals(Species("Human"), aria.details.species)

    @Test
    fun `has level`() = assertEquals(Level(1), aria.details.level)

    @Test
    fun `has class`() = assertEquals(CharacterClass.PALADIN, aria.details.characterClass)

    @Test
    fun `has null armour class override by default`() = assertNull(aria.details.armourClassOverride)

    @Test
    fun `has armour class override when provided`() {
        val character = Character(
            CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(1), ariaScores, armourClassOverride = 15)
        )
        assertEquals(15, character.details.armourClassOverride)
    }

    @Test
    fun `calculates proficiency bonus according to 5e rules`() {
        assertEquals(2, Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(1))).proficiencyBonus())
        assertEquals(2, Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(4))).proficiencyBonus())
        assertEquals(3, Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(5))).proficiencyBonus())
        assertEquals(3, Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(8))).proficiencyBonus())
        assertEquals(4, Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(9))).proficiencyBonus())
        assertEquals(4, Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(12))).proficiencyBonus())
        assertEquals(5, Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(13))).proficiencyBonus())
        assertEquals(5, Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(16))).proficiencyBonus())
        assertEquals(6, Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(17))).proficiencyBonus())
        assertEquals(6, Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(20))).proficiencyBonus())
    }

    @Test
    fun `returns expected hitpoints`() {
        assertEquals(HitPoints(11), aria.maxHitPoints())
    }

    @Test
    fun `returns expected armour class`() {
        assertEquals(9, aria.armourClass())
    }

    @Test
    fun `returns override armour class when override is set`() {
        val character = Character(
            CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.PALADIN, Level(1), ariaScores, armourClassOverride = 18)
        )
        assertEquals(18, character.armourClass())
    }

    @Test
    fun `returns expected strength stat`() {
        assertEquals(
            Character.StatResult(score = AbilityScore(15), savingThrow = 2, proficient = false),
            aria.getStat(ScoreName.STRENGTH),
        )
    }

    @Test
    fun `returns expected dexterity stat`() {
        assertEquals(
            Character.StatResult(score = AbilityScore(8), savingThrow = -1, proficient = false),
            aria.getStat(ScoreName.DEXTERITY),
        )
    }

    @Test
    fun `returns expected constitution stat`() {
        assertEquals(
            Character.StatResult(score = AbilityScore(13), savingThrow = 1, proficient = false),
            aria.getStat(ScoreName.CONSTITUTION),
        )
    }

    @Test
    fun `returns expected intelligence stat`() {
        assertEquals(
            Character.StatResult(score = AbilityScore(10), savingThrow = 0, proficient = false),
            aria.getStat(ScoreName.INTELLIGENCE),
        )
    }

    @Test
    fun `returns expected wisdom stat with proficient save`() {
        assertEquals(
            Character.StatResult(score = AbilityScore(12), savingThrow = 3, proficient = true),
            aria.getStat(ScoreName.WISDOM),
        )
    }

    @Test
    fun `returns expected charisma stat with proficient save`() {
        assertEquals(
            Character.StatResult(score = AbilityScore(14), savingThrow = 4, proficient = true),
            aria.getStat(ScoreName.CHARISMA),
        )
    }

    @Test
    fun `calculates hit points for wizard with d6 hit die`() {
        val wizard = Character(
            CharacterDetails(
                Name("Mage"),
                Species("Elf"),
                CharacterClass.WIZARD,
                Level(1),
                AbilityScores(AbilityScore(10), AbilityScore(10), AbilityScore(14), AbilityScore(16), AbilityScore(10), AbilityScore(10))
            )
        )
        assertEquals(HitPoints(8), wizard.maxHitPoints())
    }

    @Test
    fun `calculates hit points for barbarian with d12 hit die`() {
        val barb = Character(
            CharacterDetails(
                Name("Conan"),
                Species("Human"),
                CharacterClass.BARBARIAN,
                Level(1),
                AbilityScores(AbilityScore(16), AbilityScore(14), AbilityScore(16), AbilityScore(8), AbilityScore(12), AbilityScore(8))
            )
        )
        assertEquals(HitPoints(15), barb.maxHitPoints())
    }

    @Test
    fun `adds fixed hit points plus constitution modifier for each level after the first`() {
        val fighter = Character(
            CharacterDetails(
                Name("Gimli"),
                Species("Dwarf"),
                CharacterClass.FIGHTER,
                Level(5),
                AbilityScores(AbilityScore(15), AbilityScore(13), AbilityScore(14), AbilityScore(10), AbilityScore(12), AbilityScore(8))
            )
        )
        assertEquals(HitPoints(44), fighter.maxHitPoints())
    }

    @Test
    fun `gains at least one hit point per level with a very low constitution`() {
        val wizard = Character(
            CharacterDetails(
                Name("Frail"),
                Species("Human"),
                CharacterClass.WIZARD,
                Level(3),
                AbilityScores(AbilityScore(10), AbilityScore(10), AbilityScore(1), AbilityScore(16), AbilityScore(10), AbilityScore(10))
            )
        )
        assertEquals(HitPoints(3), wizard.maxHitPoints())
    }

    @Test
    fun `marks proficient saving throws for wizard`() {
        val wizard = Character(
            CharacterDetails(
                Name("Mage"),
                Species("Elf"),
                CharacterClass.WIZARD,
                Level(1),
                AbilityScores(AbilityScore(10), AbilityScore(10), AbilityScore(10), AbilityScore(16), AbilityScore(14), AbilityScore(10))
            )
        )
        assertEquals(
            Character.StatResult(score = AbilityScore(16), savingThrow = 5, proficient = true),
            wizard.getStat(ScoreName.INTELLIGENCE),
        )
        assertEquals(
            Character.StatResult(score = AbilityScore(14), savingThrow = 4, proficient = true),
            wizard.getStat(ScoreName.WISDOM),
        )
        assertEquals(
            Character.StatResult(score = AbilityScore(10), savingThrow = 0, proficient = false),
            wizard.getStat(ScoreName.CONSTITUTION),
        )
    }

    @Test
    fun `a new character is at full hit points`() {
        assertEquals(HitPoints(11), aria.maxHitPoints())
        assertEquals(HitPoints(11), aria.currentHitPoints())
        assertEquals(HitPoints(0), aria.temporaryHitPoints())
    }

    @Test
    fun `current hit points are max minus damage taken`() {
        val hurt = aria.withPlayState(PlayState(vitality = Vitality(damageTaken = HitPoints(4), temporaryHitPoints = HitPoints(2))))

        assertEquals(HitPoints(7), hurt.currentHitPoints())
        assertEquals(HitPoints(2), hurt.temporaryHitPoints())
    }

    @Test
    fun `current hit points are never negative`() {
        fun damaged(amount: Int) = PlayState(vitality = Vitality(damageTaken = HitPoints(amount)))

        assertEquals(HitPoints(0), aria.withPlayState(damaged(11)).currentHitPoints())
        assertFailsWith<IllegalArgumentException> { aria.withPlayState(damaged(12)) }
    }

    @Test
    fun `vitality rejects negative values`() {
        assertFailsWith<IllegalArgumentException> { Vitality(damageTaken = HitPoints(-1)) }
        assertFailsWith<IllegalArgumentException> { Vitality(temporaryHitPoints = HitPoints(-1)) }
    }

    @Test
    fun `editing details keeps play state`() {
        val playState = PlayState(vitality = Vitality(damageTaken = HitPoints(3), temporaryHitPoints = HitPoints(5)))

        val edited = aria.withPlayState(playState).withDetails(aria.details.copy(name = Name("Ari")))

        assertEquals(playState, edited.playState)
    }

    @Test
    fun `levelling up raises current hit points by the max hit point gain`() {
        val hurt = aria.withPlayState(PlayState(vitality = Vitality(damageTaken = HitPoints(4))))

        val levelled = hurt.withDetails(aria.details.copy(level = Level(2)))

        assertEquals(HitPoints(18), levelled.maxHitPoints())
        assertEquals(HitPoints(14), levelled.currentHitPoints())
    }

    @Test
    fun `lowering max hit points clamps damage taken`() {
        val down = aria.withPlayState(PlayState(vitality = Vitality(damageTaken = HitPoints(11))))

        val weaker = down.withDetails(
            aria.details.copy(
                abilityScores = AbilityScores(
                    AbilityScore(15),
                    AbilityScore(8),
                    AbilityScore(8),
                    AbilityScore(10),
                    AbilityScore(12),
                    AbilityScore(14)
                )
            )
        )

        assertEquals(HitPoints(9), weaker.maxHitPoints())
        assertEquals(HitPoints(9), weaker.playState.vitality.damageTaken)
        assertEquals(HitPoints(0), weaker.currentHitPoints())
    }

    private fun hp(value: Int) = HitPointAmount(value)

    @Test
    fun `damage uses up temporary hit points first`() {
        val shielded = aria.withPlayState(PlayState(vitality = Vitality(temporaryHitPoints = HitPoints(5))))

        val partly = shielded.takeDamage(hp(3))
        assertEquals(PlayState(vitality = Vitality(damageTaken = HitPoints(0), temporaryHitPoints = HitPoints(2))), partly.playState)

        val through = shielded.takeDamage(hp(8))
        assertEquals(PlayState(vitality = Vitality(damageTaken = HitPoints(3), temporaryHitPoints = HitPoints(0))), through.playState)
        assertEquals(HitPoints(8), through.currentHitPoints())
    }

    @Test
    fun `damage stops at 0 hit points`() {
        val down = aria.takeDamage(hp(50))

        assertEquals(HitPoints(11), down.playState.vitality.damageTaken)
        assertEquals(HitPoints(0), down.currentHitPoints())
    }

    @Test
    fun `healing stops at max hit points`() {
        val healed = aria.takeDamage(hp(4)).heal(hp(10))

        assertEquals(HitPoints(0), healed.playState.vitality.damageTaken)
        assertEquals(HitPoints(11), healed.currentHitPoints())
    }

    @Test
    fun `healing from 0 hit points works like any other healing`() {
        val revived = aria.takeDamage(hp(11)).heal(hp(3))

        assertEquals(HitPoints(3), revived.currentHitPoints())
    }

    @Test
    fun `temporary hit points keep the higher value`() {
        val five = aria.gainTemporaryHitPoints(hp(5))

        assertEquals(HitPoints(5), five.gainTemporaryHitPoints(hp(3)).temporaryHitPoints())
        assertEquals(HitPoints(8), five.gainTemporaryHitPoints(hp(8)).temporaryHitPoints())
    }

    @Test
    fun `hit point amounts must be at least 1`() {
        assertEquals(Validated.Valid(hp(1)), HitPointAmount.of(1))
        assertEquals(Validated.Invalid(listOf(HitPointAmountError.NotPositive)), HitPointAmount.of(0))
        assertEquals(Validated.Invalid(listOf(HitPointAmountError.NotPositive)), HitPointAmount.of(-4))
        assertFailsWith<IllegalArgumentException> { HitPointAmount(0) }
    }

    @Test
    fun `adding and removing conditions is idempotent`() {
        val poisoned = aria.addCondition(Condition.POISONED)

        assertEquals(setOf(Condition.POISONED), poisoned.addCondition(Condition.POISONED).playState.conditions)
        assertEquals(emptySet(), poisoned.removeCondition(Condition.POISONED).removeCondition(Condition.POISONED).playState.conditions)
        assertEquals(setOf(Condition.POISONED), poisoned.removeCondition(Condition.PRONE).playState.conditions)
    }

    @Test
    fun `exhaustion level is between 0 and 6`() {
        assertEquals(Validated.Valid(ExhaustionLevel(0)), ExhaustionLevel.of(0))
        assertEquals(6, aria.withExhaustion(assertValid(ExhaustionLevel.of(6))).playState.exhaustionLevel.value)
        assertEquals(Validated.Invalid(listOf(ExhaustionError.OutOfRange(0..6))), ExhaustionLevel.of(7))
        assertEquals(Validated.Invalid(listOf(ExhaustionError.OutOfRange(0..6))), ExhaustionLevel.of(-1))
        assertFailsWith<IllegalArgumentException> { ExhaustionLevel(7) }
        assertEquals(ExhaustionLevel(2), ExhaustionLevel(3).recovered())
        assertEquals(ExhaustionLevel.NONE, ExhaustionLevel.NONE.recovered())
    }

    @Test
    fun `concentration labels are trimmed, blank means no label, and have a maximum length`() {
        assertEquals(Validated.Valid(Concentration("Bless")), Concentration.of("  Bless "))
        assertEquals(Validated.Valid(Concentration(null)), Concentration.of("   "))
        assertEquals(Validated.Valid(Concentration(null)), Concentration.of(null))
        assertEquals(Validated.Valid(Concentration("x".repeat(60))), Concentration.of("x".repeat(60)))
        assertEquals(Validated.Invalid(listOf(ConcentrationError.LabelTooLong(60))), Concentration.of("x".repeat(61)))
        assertFailsWith<IllegalArgumentException> { Concentration(" Bless") }
    }

    @Test
    fun `starting and stopping concentration`() {
        val concentrating = aria.startConcentrating(Concentration("Bless"))

        assertEquals(Concentration("Bless"), concentrating.playState.concentration)
        assertEquals(null, concentrating.stopConcentrating().playState.concentration)
    }

    private fun <T> assertValid(validated: Validated<T, *>): T = (validated as Validated.Valid).value

    private fun caster(characterClass: CharacterClass, level: Int = 5) =
        Character(
            CharacterDetails(
                Name("Caster"),
                Species("Human"),
                characterClass,
                Level(level),
                AbilityScores(AbilityScore(10), AbilityScore(10), AbilityScore(10), AbilityScore(16), AbilityScore(14), AbilityScore(18))
            )
        )

    @Test
    fun `spell save DC and attack use the class's casting ability`() {
        assertEquals(
            Spellcasting(
                ScoreName.CHARISMA,
                15,
                7,
                false,
                listOf(SlotLevel(SpellLevel(1), 4, 4), SlotLevel(SpellLevel(2), 3, 3), SlotLevel(SpellLevel(3), 2, 2)),
            ),
            caster(CharacterClass.BARD).spellcasting()
        )
        assertEquals(13, caster(CharacterClass.CLERIC).spellcasting()?.saveDc)
        assertEquals(5, caster(CharacterClass.DRUID).spellcasting()?.attackBonus)
        assertEquals(13, caster(CharacterClass.RANGER).spellcasting()?.saveDc)
        assertEquals(14, caster(CharacterClass.WIZARD).spellcasting()?.saveDc)
        assertEquals(15, caster(CharacterClass.PALADIN).spellcasting()?.saveDc)
        assertEquals(true, caster(CharacterClass.WARLOCK).spellcasting()?.pactMagic)
    }

    @Test
    fun `non-casters have no spellcasting`() {
        listOf(CharacterClass.BARBARIAN, CharacterClass.FIGHTER, CharacterClass.MONK, CharacterClass.ROGUE).forEach {
            assertNull(caster(it).spellcasting())
        }
    }

    @Test
    fun `spending stops at 0 slots and restoring stops at max`() {
        val bard = caster(CharacterClass.BARD, level = 3)
        val spent = bard.spendSlot(SpellLevel(2)).spent().spendSlot(SpellLevel(2)).spent()

        assertEquals(SlotSpend.NoneLeft, spent.spendSlot(SpellLevel(2)))
        assertEquals(SlotSpend.NoSuchLevel, bard.spendSlot(SpellLevel(4)))
        assertEquals(0, spent.spellcasting()?.slots?.first { it.level == SpellLevel(2) }?.remaining)
        val restored = spent.restoreSlot(SpellLevel(2)).restored().restoreSlot(SpellLevel(2)).restored()
            .restoreSlot(SpellLevel(2)).restored()
        assertEquals(emptyMap(), restored.playState.spentSlots)
        assertEquals(SlotRestore.NoSuchLevel, bard.restoreSlot(SpellLevel(4)))
    }

    @Test
    fun `spent slots are clamped when the character levels down`() {
        val bard = caster(CharacterClass.BARD, level = 3)
        val spent = bard.spendSlot(SpellLevel(1)).spent().spendSlot(SpellLevel(2)).spent()
            .spendSlot(SpellLevel(1)).spent().spendSlot(SpellLevel(1)).spent().spendSlot(SpellLevel(1)).spent()

        val levelOne = spent.withDetails(spent.details.copy(level = Level(1)))

        assertEquals(slotsOf(1 to 2), levelOne.playState.spentSlots)
    }

    @Test
    fun `spent slots must fit the character's slots`() {
        assertFailsWith<IllegalArgumentException> {
            caster(CharacterClass.FIGHTER).withPlayState(PlayState(spentSlots = slotsOf(1 to 1)))
        }
    }
}
