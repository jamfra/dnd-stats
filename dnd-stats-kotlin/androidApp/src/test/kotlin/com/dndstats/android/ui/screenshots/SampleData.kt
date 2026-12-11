package com.dndstats.android.ui.screenshots

import com.dndstats.android.ui.characterform.Ability
import com.dndstats.android.ui.characterform.CharacterFormActions
import com.dndstats.android.ui.characterform.CharacterFormUiState
import com.dndstats.android.ui.characterlist.CharacterListActions
import com.dndstats.android.ui.charactersheet.CombatActions
import com.dndstats.android.ui.charactersheet.ConditionActions
import com.dndstats.android.ui.charactersheet.ConditionChip
import com.dndstats.android.ui.charactersheet.FeatureActions
import com.dndstats.android.ui.charactersheet.HitPointActions
import com.dndstats.android.ui.charactersheet.ItemActions
import com.dndstats.android.ui.charactersheet.NoticeActions
import com.dndstats.android.ui.charactersheet.PlayActions
import com.dndstats.android.ui.charactersheet.SheetActions
import com.dndstats.android.ui.charactersheet.SpellActions
import com.dndstats.android.ui.charactersheet.WeaponActions
import com.dndstats.android.ui.featureform.FeatureFormActions
import com.dndstats.android.ui.featureform.FeatureFormUiState
import com.dndstats.android.ui.hitpoints.HitPointFormActions
import com.dndstats.android.ui.hitpoints.HitPointFormUiState
import com.dndstats.android.ui.itemform.ItemFormActions
import com.dndstats.android.ui.itemform.ItemFormUiState
import com.dndstats.android.ui.rest.RestFormActions
import com.dndstats.android.ui.rest.RestFormUiState
import com.dndstats.android.ui.weaponform.WeaponFormActions
import com.dndstats.android.ui.weaponform.WeaponFormUiState
import com.dndstats.usecases.AbilityOption
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.RechargeOption
import com.dndstats.usecases.UsesOption
import com.dndstats.usecases.WeaponAbilityOption
import com.dndstats.usecases.character.ListCharacters.CharacterSummary
import com.dndstats.usecases.character.PreviewCharacter
import com.dndstats.usecases.combat.CombatState
import com.dndstats.usecases.combat.Slot
import com.dndstats.usecases.features.PreviewFeature
import com.dndstats.usecases.items.PreviewItem
import com.dndstats.usecases.log.GetLog
import com.dndstats.usecases.log.LogEvent
import com.dndstats.usecases.log.LogEventKind
import com.dndstats.usecases.play.ActiveConditions
import com.dndstats.usecases.play.HitPointChange
import com.dndstats.usecases.rest.RestKind
import com.dndstats.usecases.rest.RestOutcome
import com.dndstats.usecases.sheet.AbilityStat
import com.dndstats.usecases.sheet.CharacterSheet
import com.dndstats.usecases.sheet.EquippedWeapon
import com.dndstats.usecases.sheet.FeatureSummary
import com.dndstats.usecases.sheet.HitDiceSummary
import com.dndstats.usecases.sheet.ItemSummary
import com.dndstats.usecases.sheet.SlotSummary
import com.dndstats.usecases.sheet.SpellcastingSummary
import com.dndstats.usecases.sheet.WeaponSummary
import com.dndstats.usecases.weapons.PreviewAttack
import kotlin.uuid.Uuid

object SampleData {
    private fun id(n: Int) = Uuid.parse("00000000-0000-0000-0000-%012d".format(n))

    private fun sampleFeature(
        n: Int,
        name: String,
        cost: ActionCostOption,
        max: Int,
        remaining: Int,
        recharge: RechargeOption = RechargeOption.SHORT_REST,
    ) = FeatureSummary(id(n), name, cost, UsesOption.FIXED, max, AbilityOption.CHARISMA, recharge, max, remaining)

    private val longswordId = id(11)

    val characters = listOf(
        CharacterSummary(id(1), "Brakka Stonehelm", "Dwarf", ClassOption.FIGHTER, 5, 18, 44, 31, listOf("Poisoned")),
        CharacterSummary(id(2), "Ilse Vantor", "Human", ClassOption.WIZARD, 3, 12, 14, 14),
        CharacterSummary(id(3), "Pip Underbough", "Halfling", ClassOption.ROGUE, 4, 14, 27, 9),
    )

    private val weapons = listOf(
        WeaponSummary(longswordId, "Longsword +1", 1, 8, "1d8", DamageTypeOption.SLASHING, WeaponAbilityOption.STRENGTH, 1, true, 7, 4),
        WeaponSummary(id(12), "Handaxe", 1, 6, "1d6", DamageTypeOption.SLASHING, WeaponAbilityOption.STRENGTH, 0, true, 6, 3),
        WeaponSummary(id(13), "Light crossbow", 1, 8, "1d8", DamageTypeOption.PIERCING, WeaponAbilityOption.DEXTERITY, 0, true, 4, 1),
    )

    val brakka = CharacterSheet(
        name = "Brakka Stonehelm",
        species = "Dwarf",
        level = 5,
        characterClass = ClassOption.FIGHTER,
        proficiencyBonus = 3,
        abilityScores = mapOf(
            "strength" to AbilityStat(16, 3, 6, true),
            "dexterity" to AbilityStat(12, 1, 1, false),
            "constitution" to AbilityStat(15, 2, 5, true),
            "intelligence" to AbilityStat(10, 0, 0, false),
            "wisdom" to AbilityStat(13, 1, 1, false),
            "charisma" to AbilityStat(8, -1, -1, false),
        ),
        hitpoints = 44,
        currentHitpoints = 31,
        temporaryHitpoints = 5,
        armourClass = 18,
        armourClassOverride = 18,
        speed = 25,
        equipped = EquippedWeapon(longswordId, "Longsword +1", 7, "1d8", 4, DamageTypeOption.SLASHING),
        weapons = weapons,
        conditions = ActiveConditions(conditions = listOf("Poisoned")),
        hitDice = HitDiceSummary(dieSize = 10, total = 5, remaining = 3),
        features = listOf(
            sampleFeature(21, "Action Surge", ActionCostOption.FREE, max = 1, remaining = 0),
            sampleFeature(22, "Second Wind", ActionCostOption.BONUS_ACTION, max = 1, remaining = 1),
            sampleFeature(23, "Indomitable", ActionCostOption.FREE, max = 1, remaining = 1, recharge = RechargeOption.LONG_REST),
            sampleFeature(24, "Superiority Dice", ActionCostOption.FREE, max = 4, remaining = 2),
        ),
        items = listOf(
            ItemSummary(id(31), "Potion of healing", 2, ActionCostOption.ACTION, "2d4 + 2", 7, 2, 4, 2),
            ItemSummary(id(32), "Crossbow bolts", 18, null, null, null, null, null, null),
            ItemSummary(id(33), "Rope (50 ft)", 1, null, null, null, null, null, null),
        ),
    )

    val brakkaUnequipped = brakka.copy(equipped = null)

    private val brakkaPreview = PreviewCharacter.Output(
        modifiers = mapOf(
            "strength" to 3,
            "dexterity" to 1,
            "constitution" to 2,
            "intelligence" to 0,
            "wisdom" to 1,
            "charisma" to -1,
        ),
        calculatedArmourClass = 11,
        armourClass = 18,
        hitpoints = 44,
        proficiencyBonus = 3,
        hitDie = 10,
        savingThrowProficiencies = listOf(AbilityOption.STRENGTH, AbilityOption.CONSTITUTION),
        errors = emptyList(),
    )

    val characterFormOverrideOn = CharacterFormUiState(
        name = "Brakka Stonehelm",
        species = "Dwarf",
        characterClass = ClassOption.FIGHTER,
        level = "5",
        abilityScores = mapOf(
            Ability.STRENGTH to "16",
            Ability.DEXTERITY to "12",
            Ability.CONSTITUTION to "15",
            Ability.INTELLIGENCE to "10",
            Ability.WISDOM to "13",
            Ability.CHARISMA to "8",
        ),
        armourClassOverride = "18",
        speed = "25",
        overrideArmourClass = true,
        preview = brakkaPreview,
        isEditing = true,
    )

    val characterFormOverrideOff = characterFormOverrideOn.copy(
        armourClassOverride = "",
        overrideArmourClass = false,
        preview = brakkaPreview.copy(armourClass = 11),
    )

    val weaponForm = WeaponFormUiState(
        name = "Longsword +1",
        diceCount = "1",
        dieSize = 8,
        damageType = DamageTypeOption.SLASHING,
        ability = WeaponAbilityOption.STRENGTH,
        magicBonus = "1",
        proficient = true,
        isEdit = true,
        preview = PreviewAttack.Output.Preview(7, "1d8", 4, DamageTypeOption.SLASHING),
        characterName = "Brakka Stonehelm",
    )

    val listActions = CharacterListActions({}, {}, {}, {}, {})
    val conditionActions = object : ConditionActions {
        override fun openAddSheet() = Unit
        override fun closeAddSheet() = Unit
        override fun add(condition: String) = Unit
        override fun startExhaustion() = Unit
        override fun setExhaustion(level: Int) = Unit
        override fun startConcentrating(label: String) = Unit
        override fun remove(chip: ConditionChip) = Unit
        override fun undoRemove() = Unit
        override fun clearUndo() = Unit
    }

    val combatActions = object : CombatActions {
        override fun startCombat() = Unit
        override fun endCombat() = Unit
        override fun startTurn() = Unit
        override fun setSlot(slot: Slot, used: Boolean) = Unit
        override fun setMovement(feet: Int) = Unit
    }

    private const val NOON_7_DEC_2026 = 1_796_644_800_000L

    val log = GetLog.Output.Found(
        sessions = listOf(
            GetLog.Session(
                number = 2,
                current = true,
                endedAt = null,
                lines = listOf(
                    GetLog.Line(id(41), NOON_7_DEC_2026, 3, LogEvent(LogEventKind.DAMAGE, amount = 8)),
                    GetLog.Line(id(42), NOON_7_DEC_2026, 2, LogEvent(LogEventKind.FEATURE_USED, name = "Action Surge")),
                    GetLog.Line(id(43), NOON_7_DEC_2026, 1, LogEvent(LogEventKind.COMBAT_STARTED)),
                    GetLog.Line(id(44), NOON_7_DEC_2026, null, LogEvent(LogEventKind.ITEM_USED, name = "Potion of healing", amount = 7)),
                    GetLog.Line(id(45), NOON_7_DEC_2026, null, LogEvent(LogEventKind.LONG_REST)),
                ),
            ),
            GetLog.Session(
                number = 1,
                current = false,
                endedAt = NOON_7_DEC_2026,
                lines = listOf(GetLog.Line(id(46), NOON_7_DEC_2026, null, LogEvent(LogEventKind.CONDITION_ADDED, name = "Poisoned"))),
            ),
        ),
        undoableEntryId = id(41),
    )

    val brakkaInCombat = brakka.copy(combat = CombatState(3, actionUsed = true, bonusUsed = false, reactionUsed = false, feetMoved = 15))

    val sheetActions = SheetActions(
        play = PlayActions(
            HitPointActions({
            }, {}),
            conditionActions,
            combatActions,
            onRest = {},
            onUndo = {},
            notices = NoticeActions({}, {}),
        ),
        weapons = WeaponActions({}, {}, {}, {}),
        features = FeatureActions({}, {}, {}, {}),
        spells = SpellActions({}, {}),
        items = ItemActions({}, {}, {}, { _, _ -> }),
        onSelectTab = {},
    )

    val ilse = CharacterSheet(
        name = "Ilse Vantor",
        species = "Human",
        level = 3,
        characterClass = ClassOption.WIZARD,
        proficiencyBonus = 2,
        abilityScores = brakka.abilityScores,
        hitpoints = 14,
        currentHitpoints = 14,
        temporaryHitpoints = 0,
        armourClass = 12,
        spellcasting = SpellcastingSummary(
            ability = AbilityOption.INTELLIGENCE,
            saveDc = 13,
            attackBonus = 5,
            pactMagic = false,
            recharge = RechargeOption.LONG_REST,
            slots = listOf(SlotSummary(1, 4, 2), SlotSummary(2, 2, 2)),
        ),
    )

    val featureForm = FeatureFormUiState(
        name = "Action Surge",
        actionCost = ActionCostOption.FREE,
        uses = UsesOption.FIXED,
        fixedUses = "1",
        recharge = RechargeOption.SHORT_REST,
        isEdit = true,
        characterName = "Brakka Stonehelm",
        preview = PreviewFeature.Output.Preview(1, RechargeOption.SHORT_REST),
    )

    val itemForm = ItemFormUiState(
        name = "Potion of healing",
        count = "2",
        actionCost = ActionCostOption.ACTION,
        heals = true,
        healingDiceCount = "2",
        healingDieSize = 4,
        healingBonus = "2",
        isEdit = true,
        preview = PreviewItem.Output.Preview("2d4 + 2", 7),
    )

    val itemFormActions = object : ItemFormActions {
        override fun onNameChange(value: String) = Unit
        override fun onCountChange(value: String) = Unit
        override fun onActionCostChange(value: ActionCostOption?) = Unit
        override fun onHealsChange(value: Boolean) = Unit
        override fun onHealingDiceCountChange(value: String) = Unit
        override fun onHealingDieSizeChange(value: Int) = Unit
        override fun onHealingBonusChange(value: String) = Unit
        override fun submit() = Unit
        override fun delete() = Unit
    }

    val restForm = RestFormUiState(
        rolls = listOf("6", "3"),
        hitDieSize = 10,
        hitDiceRemaining = 3,
        constitutionModifier = 2,
        preview = RestOutcome(31, 44, listOf(8, 5), 2, 0, listOf("Action Surge"), emptyList(), 0, 0, false),
    )

    val restFormActions = object : RestFormActions {
        override fun onKindChange(kind: RestKind) = Unit
        override fun spendHitDie() = Unit
        override fun onRollChange(index: Int, value: String) = Unit
        override fun removeRoll(index: Int) = Unit
        override fun confirm() = Unit
    }

    val featureFormActions = object : FeatureFormActions {
        override fun onNameChange(value: String) = Unit
        override fun onActionCostChange(value: ActionCostOption) = Unit
        override fun onUsesChange(value: UsesOption) = Unit
        override fun onFixedUsesChange(value: String) = Unit
        override fun onAbilityChange(value: AbilityOption) = Unit
        override fun onRechargeChange(value: RechargeOption) = Unit
        override fun submit() = Unit
        override fun delete() = Unit
    }

    val damageForm = HitPointFormUiState(change = HitPointChange.DAMAGE, amount = "8", preview = "31 → 28 · temp 5 → 0")

    val hitPointFormActions = object : HitPointFormActions {
        override fun onAmountChange(value: String) = Unit
        override fun onChangeTypeChange(change: HitPointChange) = Unit
        override fun apply() = Unit
    }

    val characterFormActions = object : CharacterFormActions {
        override fun onNameChange(value: String) = Unit
        override fun onSpeciesChange(value: String) = Unit
        override fun onClassChange(value: ClassOption) = Unit
        override fun onLevelChange(value: String) = Unit
        override fun onSpeedChange(value: String) = Unit
        override fun incrementLevel() = Unit
        override fun decrementLevel() = Unit
        override fun onAbilityScoreChange(ability: Ability, value: String) = Unit
        override fun onArmourClassOverrideChange(value: String) = Unit
        override fun onOverrideArmourClassChange(enabled: Boolean) = Unit
        override fun submit() = Unit
    }

    val weaponFormActions = object : WeaponFormActions {
        override fun onNameChange(value: String) = Unit
        override fun onDiceCountChange(value: String) = Unit
        override fun onDieSizeChange(value: Int) = Unit
        override fun onDamageTypeChange(value: DamageTypeOption) = Unit
        override fun onAbilityChange(value: WeaponAbilityOption) = Unit
        override fun onMagicBonusChange(value: String) = Unit
        override fun onProficientChange(value: Boolean) = Unit
        override fun submit() = Unit
    }
}
