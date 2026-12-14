package com.dndstats.usecases.sheet

import com.dndstats.domain.AbilityScores
import com.dndstats.domain.ActionCost
import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Combat
import com.dndstats.domain.Concentration
import com.dndstats.domain.Condition
import com.dndstats.domain.ExhaustionLevel
import com.dndstats.domain.Feature
import com.dndstats.domain.HitPoints
import com.dndstats.domain.Level
import com.dndstats.domain.Name
import com.dndstats.domain.PlayState
import com.dndstats.domain.Recharge
import com.dndstats.domain.Species
import com.dndstats.domain.TurnSlot
import com.dndstats.domain.UsesFormula
import com.dndstats.domain.Vitality
import com.dndstats.domain.WeaponAbility
import com.dndstats.domain.addFeature
import com.dndstats.domain.equip
import com.dndstats.domain.equipped
import com.dndstats.domain.useFeature
import com.dndstats.domain.used
import com.dndstats.usecases.AbilityOption
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.RechargeOption
import com.dndstats.usecases.UsesOption
import com.dndstats.usecases.characterWith
import com.dndstats.usecases.combat.CombatState
import com.dndstats.usecases.mockStore
import com.dndstats.usecases.play.ActiveConditions
import com.dndstats.usecases.play.concentration
import com.dndstats.usecases.play.exhaustionLevel
import com.dndstats.usecases.weaponWithId
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.test.assertIs
import kotlin.uuid.Uuid

class GetCharacterSheetTest {

    private val store = mockStore()
    private val getCharacterSheet = GetCharacterSheet(store)
    private val mockCharacter = Character(
        CharacterDetails(Name("test"), Species("human"), CharacterClass.PALADIN, Level(1), AbilityScores.default())
    )

    @Test
    fun `builds sheet from character`() {
        every { store.get(any()) } returns mockCharacter

        val result = getCharacterSheet.execute(GetCharacterSheet.Input(Uuid.random()))

        assertEquals(
            CharacterSheet(
                name = "test",
                species = "human",
                level = 1,
                characterClass = ClassOption.PALADIN,
                proficiencyBonus = 2,
                abilityScores = mapOf(
                    "strength" to AbilityStat(15, 2, 2, false),
                    "dexterity" to AbilityStat(13, 1, 1, false),
                    "constitution" to AbilityStat(14, 2, 2, false),
                    "intelligence" to AbilityStat(10, 0, 0, false),
                    "wisdom" to AbilityStat(12, 1, 3, true),
                    "charisma" to AbilityStat(8, -1, 1, true),
                ),
                hitpoints = 12,
                currentHitpoints = 12,
                temporaryHitpoints = 0,
                armourClass = 11,
                armourClassOverride = null,
                equipped = null,
                weapons = emptyList(),
                spellcasting = SpellcastingSummary(AbilityOption.CHARISMA, 9, 1, false, RechargeOption.LONG_REST, emptyList()),
                hitDice = HitDiceSummary(dieSize = 10, total = 1, remaining = 1),
            ),
            assertIs<GetCharacterSheet.Output.Found>(result).sheet,
        )
    }

    @Test
    fun `shows current and temporary hit points from play state`() {
        val hurt = PlayState(vitality = Vitality(damageTaken = HitPoints(5), temporaryHitPoints = HitPoints(3)))
        every { store.get(any()) } returns mockCharacter.withPlayState(hurt)

        val sheet = assertIs<GetCharacterSheet.Output.Found>(getCharacterSheet.execute(GetCharacterSheet.Input(Uuid.random()))).sheet

        assertEquals(12, sheet.hitpoints)
        assertEquals(7, sheet.currentHitpoints)
        assertEquals(3, sheet.temporaryHitpoints)
    }

    @Test
    fun `shows active conditions as display strings`() {
        every { store.get(any()) } returns mockCharacter.withPlayState(
            PlayState(conditions = setOf(Condition.PRONE, Condition.POISONED), exhaustionLevel = ExhaustionLevel(2), concentration = Concentration("Bless"))
        )

        val conditions = assertIs<GetCharacterSheet.Output.Found>(
            getCharacterSheet.execute(GetCharacterSheet.Input(Uuid.random()))
        ).sheet.conditions

        assertEquals(ActiveConditions(listOf("Poisoned", "Prone"), 2, true, "Bless"), conditions)
        assertEquals(listOf("Poisoned", "Prone", "Exhaustion 2", "Concentrating: Bless"), conditions.labels)
        assertEquals(listOf("Concentrating"), ActiveConditions(concentrating = true).labels)
    }

    @Test
    fun `lists features with max and remaining uses`() {
        val surge =
            Feature(Uuid.random(), Name("Action Surge"), ActionCost.FREE, UsesFormula.Fixed(2), Recharge.SHORT_REST)
        every { store.get(any()) } returns mockCharacter.addFeature(surge).useFeature(surge.id).used()

        val features = assertIs<GetCharacterSheet.Output.Found>(
            getCharacterSheet.execute(GetCharacterSheet.Input(Uuid.random()))
        ).sheet.features

        assertEquals(
            listOf(
                FeatureSummary(
                    surge.id,
                    "Action Surge",
                    ActionCostOption.FREE,
                    UsesOption.FIXED,
                    2,
                    AbilityOption.CHARISMA,
                    RechargeOption.SHORT_REST,
                    2,
                    1,
                ),
            ),
            features,
        )
    }

    @Test
    fun `exposes combat state`() {
        val combat = Combat(round = 2, usedSlots = setOf(TurnSlot.BONUS_ACTION))
        every { store.get(any()) } returns mockCharacter.withPlayState(PlayState(combat = combat))

        val sheet = assertIs<GetCharacterSheet.Output.Found>(getCharacterSheet.execute(GetCharacterSheet.Input(Uuid.random()))).sheet

        assertEquals(CombatState(2, actionUsed = false, bonusUsed = true, reactionUsed = false, feetMoved = 0), sheet.combat)
    }

    @Test
    fun `includes armour class override when present`() {
        val characterWithOverride = Character(
            CharacterDetails(
                Name("test"),
                Species("human"),
                CharacterClass.PALADIN,
                Level(1),
                AbilityScores.default(),
                armourClassOverride = 18
            )
        )
        every { store.get(any()) } returns characterWithOverride

        val result = getCharacterSheet.execute(GetCharacterSheet.Input(Uuid.random()))

        assertEquals(18, assertIs<GetCharacterSheet.Output.Found>(result).sheet.armourClassOverride)
        assertEquals(18, assertIs<GetCharacterSheet.Output.Found>(result).sheet.armourClass)
    }

    @Test
    fun `shows the equipped weapon's attack and damage`() {
        val sword = weaponWithId(Uuid.random(), "Sword")
        every { store.get(any()) } returns characterWith(sword, weaponWithId(Uuid.random(), "Axe")).equip(sword.id).equipped()

        val result = getCharacterSheet.execute(GetCharacterSheet.Input(Uuid.random()))

        assertEquals(
            EquippedWeapon(
                weaponId = sword.id,
                name = "Sword",
                attackBonus = 5,
                damageDice = "1d8",
                damageBonus = 3,
                damageType = DamageTypeOption.SLASHING,
            ),
            assertIs<GetCharacterSheet.Output.Found>(result).sheet.equipped,
        )
    }

    @Test
    fun `shows attack and damage bonus for every carried weapon`() {
        val proficientMagic = weaponWithId(Uuid.random(), "Sword")
        val notProficient = weaponWithId(Uuid.random(), "Whip").copy(proficient = false)
        val dexterityWeapon = weaponWithId(Uuid.random(), "Dagger").copy(ability = WeaponAbility.DEXTERITY, magicBonus = 0)
        every { store.get(any()) } returns characterWith(proficientMagic, notProficient, dexterityWeapon)

        val result = getCharacterSheet.execute(GetCharacterSheet.Input(Uuid.random()))

        val bonuses = assertIs<GetCharacterSheet.Output.Found>(result).sheet.weapons
            .map { Triple(it.name, it.attackBonus, it.damageBonus) }
        assertEquals(
            listOf(Triple("Sword", 5, 3), Triple("Whip", 3, 3), Triple("Dagger", 3, 1)),
            bonuses,
        )
    }

    @Test
    fun `reports a character that does not exist`() {
        every { store.get(any()) } returns null

        assertEquals(
            GetCharacterSheet.Output.NotFound,
            getCharacterSheet.execute(GetCharacterSheet.Input(Uuid.random()))
        )
    }
}
