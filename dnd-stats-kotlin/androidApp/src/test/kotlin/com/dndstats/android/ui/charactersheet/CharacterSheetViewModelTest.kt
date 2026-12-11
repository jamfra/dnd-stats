package com.dndstats.android.ui.charactersheet

import com.dndstats.android.ui.IoDispatcherGuard
import com.dndstats.android.ui.NO_SLOTS_LEFT
import com.dndstats.android.ui.fixedFeature
import com.dndstats.android.ui.id
import com.dndstats.android.ui.weaponId
import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.WeaponAbilityOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.combat.CombatState
import com.dndstats.usecases.combat.EndCombat
import com.dndstats.usecases.combat.SetMovement
import com.dndstats.usecases.combat.SetTurnSlot
import com.dndstats.usecases.combat.Slot
import com.dndstats.usecases.combat.StartCombat
import com.dndstats.usecases.combat.StartTurn
import com.dndstats.usecases.features.AddFeature
import com.dndstats.usecases.features.RestoreFeatureUse
import com.dndstats.usecases.features.UseFeature
import com.dndstats.usecases.items.AddItem
import com.dndstats.usecases.items.AdjustItemCount
import com.dndstats.usecases.items.ItemInput
import com.dndstats.usecases.items.UseItem
import com.dndstats.usecases.log.GetLog
import com.dndstats.usecases.log.LogEvent
import com.dndstats.usecases.log.LogEventKind
import com.dndstats.usecases.log.UndoLastEntry
import com.dndstats.usecases.play.ActiveConditions
import com.dndstats.usecases.play.AddCondition
import com.dndstats.usecases.play.RemoveCondition
import com.dndstats.usecases.play.RestoreSpellSlot
import com.dndstats.usecases.play.SetExhaustionLevel
import com.dndstats.usecases.play.SpendSpellSlot
import com.dndstats.usecases.play.StartConcentrating
import com.dndstats.usecases.play.StopConcentrating
import com.dndstats.usecases.sheet.GetCharacterSheet
import com.dndstats.usecases.sheet.ItemSummary
import com.dndstats.usecases.sheet.SlotSummary
import com.dndstats.usecases.weapons.AddWeapon
import com.dndstats.usecases.weapons.DeleteWeapon
import com.dndstats.usecases.weapons.EquipWeapon
import com.dndstats.usecases.weapons.UnequipWeapon
import com.dndstats.usecases.weapons.WeaponInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class CharacterSheetViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val io = IoDispatcherGuard(testDispatcher)
    private lateinit var store: InMemoryCharacterStore
    private lateinit var createCharacter: CreateCharacter

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        store = InMemoryCharacterStore()
        createCharacter = CreateCharacter(store)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        assertEquals(emptyList(), io.violations)
    }

    private fun sheetViewModel(id: Uuid) = CharacterSheetViewModel(
        SheetUseCases(
            GetCharacterSheet(io.guard(store)),
            LogUseCases(GetLog(io.guard(store)), UndoLastEntry(io.guard(store))),
            GearUseCases(
                DeleteWeapon(io.guard(store)),
                EquipWeapon(io.guard(store)),
                UnequipWeapon(io.guard(store)),
                UseItem(io.guard(store)),
                AdjustItemCount(io.guard(store)),
            ),
            ConditionUseCases(
                AddCondition(io.guard(store)),
                RemoveCondition(io.guard(store)),
                SetExhaustionLevel(io.guard(store)),
                StartConcentrating(io.guard(store)),
                StopConcentrating(io.guard(store)),
            ),
            ResourceUseCases(
                UseFeature(io.guard(store)),
                RestoreFeatureUse(io.guard(store)),
                SpendSpellSlot(io.guard(store)),
                RestoreSpellSlot(io.guard(store)),
            ),
            CombatUseCases(
                StartCombat(io.guard(store)),
                EndCombat(io.guard(store)),
                StartTurn(io.guard(store)),
                SetTurnSlot(io.guard(store)),
                SetMovement(io.guard(store)),
            ),
        ),
        id,
        io.dispatcher,
    )

    private fun defaultScores() = CharacterInput.AbilityScoreInput(15, 13, 14, 10, 12, 8)

    @Test
    fun `loadSheet populates Success state for existing character`() = runTest {
        val output = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", ClassOption.FIGHTER, 3, defaultScores()))
        )
        val viewModel =
            sheetViewModel(output.id)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertIs<CharacterSheetUiState.Success>(state)
        assertEquals("Thorin", state.sheet.name)
        assertEquals("Dwarf", state.sheet.species)
        assertEquals(ClassOption.FIGHTER, state.sheet.characterClass)
        assertEquals(3, state.sheet.level)
    }

    @Test
    fun `loadSheet produces Error state for unknown character id`() = runTest {
        val viewModel =
            sheetViewModel(Uuid.NIL)
        advanceUntilIdle()

        assertIs<CharacterSheetUiState.Error>(viewModel.uiState.value)
    }

    private fun addWeapon(characterId: Uuid, name: String) = AddWeapon(store).execute(
        AddWeapon.Input(characterId, WeaponInput(name, 1, 8, DamageTypeOption.SLASHING, WeaponAbilityOption.STRENGTH, 0, true))
    ).weaponId

    @Test
    fun `sheet lists the character's weapons`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", ClassOption.FIGHTER, 3, defaultScores()))
        ).id
        addWeapon(id, "Axe")
        addWeapon(id, "Hammer")

        val viewModel =
            sheetViewModel(id)
        advanceUntilIdle()

        val state = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value)
        assertEquals(listOf("Axe", "Hammer"), state.sheet.weapons.map { it.name })
    }

    @Test
    fun `sheet state carries each weapon's attack and damage bonus`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", ClassOption.FIGHTER, 3, defaultScores()))
        ).id
        addWeapon(id, "Axe")

        val viewModel = sheetViewModel(id)
        advanceUntilIdle()

        val weapon = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.weapons.single()
        assertEquals(4, weapon.attackBonus)
        assertEquals(2, weapon.damageBonus)
    }

    @Test
    fun `loadSheet picks up changes made elsewhere`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", ClassOption.FIGHTER, 3, defaultScores()))
        ).id
        val viewModel =
            sheetViewModel(id)
        advanceUntilIdle()

        addWeapon(id, "Axe")
        viewModel.loadSheet()
        advanceUntilIdle()

        val state = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value)
        assertEquals(listOf("Axe"), state.sheet.weapons.map { it.name })
    }

    @Test
    fun `confirming weapon delete removes it`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", ClassOption.FIGHTER, 3, defaultScores()))
        ).id
        val axeId = addWeapon(id, "Axe")
        addWeapon(id, "Hammer")
        val viewModel =
            sheetViewModel(id)
        advanceUntilIdle()

        viewModel.requestDeleteWeapon(axeId)
        val pending = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).pendingDeleteWeapon
        assertEquals("Axe", pending?.name)

        viewModel.confirmDeleteWeapon()
        advanceUntilIdle()

        val state = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value)
        assertNull(state.pendingDeleteWeapon)
        assertEquals(listOf("Hammer"), state.sheet.weapons.map { it.name })
    }

    @Test
    fun `cancelling weapon delete keeps it`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", ClassOption.FIGHTER, 3, defaultScores()))
        ).id
        val axeId = addWeapon(id, "Axe")
        val viewModel =
            sheetViewModel(id)
        advanceUntilIdle()

        viewModel.requestDeleteWeapon(axeId)
        viewModel.cancelDeleteWeapon()
        advanceUntilIdle()

        val state = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value)
        assertNull(state.pendingDeleteWeapon)
        assertTrue(assertNotNull(store.get(id)).weapons.isNotEmpty())
    }

    @Test
    fun `equipping a weapon shows its attack and damage`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", ClassOption.FIGHTER, 3, defaultScores()))
        ).id
        val axeId = addWeapon(id, "Axe")
        val viewModel = sheetViewModel(id)
        advanceUntilIdle()

        viewModel.weapons.equip(axeId)
        advanceUntilIdle()

        val equipped = assertNotNull(assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.equipped)
        assertEquals("Axe", equipped.name)
        assertEquals(4, equipped.attackBonus)
        assertEquals(2, equipped.damageBonus)
    }

    @Test
    fun `unequipping clears the equipped weapon`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", ClassOption.FIGHTER, 3, defaultScores()))
        ).id
        val axeId = addWeapon(id, "Axe")
        val viewModel = sheetViewModel(id)
        advanceUntilIdle()
        viewModel.weapons.equip(axeId)
        advanceUntilIdle()

        viewModel.weapons.unequip()
        advanceUntilIdle()

        assertNull(assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.equipped)
    }

    @Test
    fun `equipping a weapon that no longer exists reports it`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", ClassOption.FIGHTER, 3, defaultScores()))
        ).id
        val viewModel = sheetViewModel(id)
        advanceUntilIdle()

        viewModel.weapons.equip(Uuid.random())
        advanceUntilIdle()

        assertEquals("Weapon not found", viewModel.success().message)
    }

    private fun TestScope.conditionsOf(viewModel: CharacterSheetViewModel): ActiveConditions {
        advanceUntilIdle()
        return assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.conditions
    }

    private fun CharacterSheetViewModel.conditionsState() =
        assertIs<CharacterSheetUiState.Success>(uiState.value).conditions

    private fun newCharacterId() = createCharacter.execute(
        CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", ClassOption.FIGHTER, 3, defaultScores()))
    ).id

    @Test
    fun `adding a condition shows it and closes the sheet`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        advanceUntilIdle()
        viewModel.conditions.openAddSheet()
        assertTrue(viewModel.conditionsState().addSheetOpen)

        viewModel.conditions.add("Poisoned")

        assertEquals(listOf("Poisoned"), conditionsOf(viewModel).conditions)
        assertFalse(viewModel.conditionsState().addSheetOpen)
    }

    @Test
    fun `removing a condition offers undo, which restores it and removes the log entry`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        viewModel.conditions.add("Prone")
        advanceUntilIdle()

        viewModel.conditions.remove(ConditionChip.Condition("Prone"))
        assertEquals(emptyList(), conditionsOf(viewModel).conditions)
        assertEquals(ConditionChip.Condition("Prone"), viewModel.conditionsState().removed)

        viewModel.conditions.undoRemove()
        assertEquals(listOf("Prone"), conditionsOf(viewModel).conditions)
        assertNull(viewModel.conditionsState().removed)
        val log = (viewModel.uiState.value as CharacterSheetUiState.Success).log
        val kinds = log.sessions.flatMap { it.lines }.map { it.event.kind }
        assertEquals(listOf(LogEventKind.CONDITION_ADDED), kinds)
    }

    @Test
    fun `dismissing the undo keeps the condition removed`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        viewModel.conditions.add("Prone")
        advanceUntilIdle()
        viewModel.conditions.remove(ConditionChip.Condition("Prone"))
        advanceUntilIdle()

        viewModel.conditions.clearUndo()

        assertNull(viewModel.conditionsState().removed)
        assertEquals(emptyList(), conditionsOf(viewModel).conditions)
    }

    @Test
    fun `exhaustion starts at 1 and goes up and down`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        viewModel.conditions.startExhaustion()
        assertEquals(1, conditionsOf(viewModel).exhaustionLevel)

        viewModel.conditions.setExhaustion(2)
        assertEquals(2, conditionsOf(viewModel).exhaustionLevel)

        viewModel.conditions.setExhaustion(1)
        viewModel.conditions.setExhaustion(0)
        assertEquals(0, conditionsOf(viewModel).exhaustionLevel)
    }

    @Test
    fun `removing exhaustion can be undone back to its level`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        viewModel.conditions.setExhaustion(3)
        advanceUntilIdle()

        viewModel.conditions.remove(ConditionChip.Exhaustion(3))
        assertEquals(0, conditionsOf(viewModel).exhaustionLevel)

        viewModel.conditions.undoRemove()
        assertEquals(3, conditionsOf(viewModel).exhaustionLevel)
    }

    @Test
    fun `concentrating with and without a label`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())

        viewModel.conditions.startConcentrating(" Bless ")
        assertEquals(listOf("Concentrating: Bless"), conditionsOf(viewModel).labels)

        viewModel.conditions.remove(ConditionChip.Concentration("Bless"))
        assertFalse(conditionsOf(viewModel).concentrating)
        viewModel.conditions.undoRemove()
        assertEquals(listOf("Concentrating: Bless"), conditionsOf(viewModel).labels)

        viewModel.conditions.remove(ConditionChip.Concentration("Bless"))
        viewModel.conditions.startConcentrating("")
        assertEquals(listOf("Concentrating"), conditionsOf(viewModel).labels)
    }

    @Test
    fun `a label that is too long keeps the sheet open with an error`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        advanceUntilIdle()
        viewModel.conditions.openAddSheet()

        viewModel.conditions.startConcentrating("x".repeat(61))
        advanceUntilIdle()

        assertTrue(viewModel.conditionsState().addSheetOpen)
        assertEquals("Concentration label must be 60 characters or fewer", viewModel.conditionsState().error)
        assertFalse(conditionsOf(viewModel).concentrating)
    }

    @Test
    fun `reloading the sheet keeps the undo offer`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        viewModel.conditions.add("Prone")
        advanceUntilIdle()
        viewModel.conditions.remove(ConditionChip.Condition("Prone"))
        advanceUntilIdle()

        viewModel.loadSheet()
        advanceUntilIdle()

        assertEquals(ConditionChip.Condition("Prone"), viewModel.conditionsState().removed)
    }

    @Test
    fun `using a feature spends a use and restoring gives it back`() = runTest {
        val id = newCharacterId()
        val featureId = (
            AddFeature(store).execute(AddFeature.Input(id, fixedFeature("Second Wind", ActionCostOption.BONUS_ACTION, 2)))
                as AddFeature.Output.Added
            ).featureId
        val viewModel = sheetViewModel(id)
        advanceUntilIdle()

        viewModel.resources.useFeature(featureId)
        viewModel.resources.useFeature(featureId)
        viewModel.resources.useFeature(featureId)
        advanceUntilIdle()
        val spent = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.features.single()
        assertEquals(0, spent.remainingUses)

        viewModel.resources.restoreFeatureUse(featureId)
        advanceUntilIdle()
        val restored = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.features.single()
        assertEquals(1, restored.remainingUses)
        assertEquals(2, restored.maxUses)
    }

    @Test
    fun `using a feature that no longer exists reports it`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        advanceUntilIdle()

        viewModel.resources.useFeature(Uuid.random())
        advanceUntilIdle()

        assertEquals("Feature not found", viewModel.success().message)
    }

    private fun addFeature(id: Uuid, name: String, cost: ActionCostOption) {
        AddFeature(store).execute(AddFeature.Input(id, fixedFeature(name, cost)))
    }

    private fun TestScope.sectionsOf(viewModel: CharacterSheetViewModel): List<ActionSection> {
        advanceUntilIdle()
        return assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).actionSections
    }

    @Test
    fun `the actions tab is selected by default and tabs can be switched`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        advanceUntilIdle()
        assertEquals(SheetTab.ACTIONS, assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).selectedTab)
        assertEquals(
            listOf(SheetTab.ACTIONS, SheetTab.STATS, SheetTab.GEAR, SheetTab.LOG),
            assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).tabs
        )

        viewModel.selectTab(SheetTab.GEAR)
        viewModel.loadSheet()
        advanceUntilIdle()

        assertEquals(SheetTab.GEAR, assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).selectedTab)
    }

    @Test
    fun `features are grouped by what they cost and empty sections are hidden`() = runTest {
        val id = newCharacterId()
        addFeature(id, "Second Wind", ActionCostOption.BONUS_ACTION)
        addFeature(id, "Action Surge", ActionCostOption.FREE)
        addFeature(id, "Riposte", ActionCostOption.REACTION)
        addFeature(id, "Rally", ActionCostOption.BONUS_ACTION)

        val sections = sectionsOf(sheetViewModel(id))

        val economies = sections.map { it.economy }
        assertEquals(listOf(ActionEconomy.BONUS_ACTION, ActionEconomy.REACTION, ActionEconomy.FREE), economies)
        assertEquals(
            listOf("Second Wind", "Rally"),
            sections.first().rows.map { (it as ActionRow.Feature).feature.name },
        )
    }

    @Test
    fun `attack and opportunity attack rows appear only with an equipped weapon`() = runTest {
        val id = newCharacterId()
        val weaponId = AddWeapon(store).execute(
            AddWeapon.Input(id, WeaponInput("Longsword", 1, 8, DamageTypeOption.SLASHING, WeaponAbilityOption.STRENGTH, 1, true))
        ).weaponId
        addFeature(id, "Action Surge", ActionCostOption.ACTION)
        val viewModel = sheetViewModel(id)

        assertEquals(listOf(ActionEconomy.ACTION), sectionsOf(viewModel).map { it.economy })
        assertEquals(1, sectionsOf(viewModel).single().rows.size)

        viewModel.weapons.equip(weaponId)
        val sections = sectionsOf(viewModel)

        assertEquals(listOf(ActionEconomy.ACTION, ActionEconomy.REACTION), sections.map { it.economy })
        assertEquals(ActionRow.Attack("Longsword", "1d8 + 3 slashing", 5), sections[0].rows[0])
        assertIs<ActionRow.Feature>(sections[0].rows[1])
        assertEquals(listOf(ActionRow.OpportunityAttack("Longsword", 5)), sections[1].rows)
    }

    @Test
    fun `a character with nothing to do has no action sections`() = runTest {
        assertEquals(emptyList(), sectionsOf(sheetViewModel(newCharacterId())))
    }

    private fun TestScope.combatOf(viewModel: CharacterSheetViewModel): CombatState? {
        advanceUntilIdle()
        return assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.combat
    }

    @Test
    fun `combat starts at round 1, turns advance the round and ending clears it`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        advanceUntilIdle()
        assertNull(combatOf(viewModel))

        viewModel.combat.startCombat()
        assertEquals(CombatState(1, actionUsed = false, bonusUsed = false, reactionUsed = false, feetMoved = 0), combatOf(viewModel))

        viewModel.combat.setSlot(Slot.REACTION, true)
        viewModel.combat.setMovement(15)
        assertEquals(true, combatOf(viewModel)?.reactionUsed)
        assertEquals(15, combatOf(viewModel)?.feetMoved)

        viewModel.combat.startTurn()
        assertEquals(CombatState(2, actionUsed = false, bonusUsed = false, reactionUsed = false, feetMoved = 0), combatOf(viewModel))

        viewModel.combat.endCombat()
        assertNull(combatOf(viewModel))
    }

    @Test
    fun `using a feature in combat ticks its slot and dims that section`() = runTest {
        val id = newCharacterId()
        addFeature(id, "Second Wind", ActionCostOption.BONUS_ACTION)
        addFeature(id, "Action Surge", ActionCostOption.FREE)
        val viewModel = sheetViewModel(id)
        viewModel.combat.startCombat()
        advanceUntilIdle()
        val secondWind = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.features.first {
            it.name == "Second Wind"
        }

        viewModel.resources.useFeature(secondWind.id)
        val sections = sectionsOf(viewModel)

        assertEquals(true, combatOf(viewModel)?.bonusUsed)
        assertEquals(listOf(true, false), sections.map { it.spent })
    }

    @Test
    fun `nothing is dimmed outside combat`() = runTest {
        val id = newCharacterId()
        addFeature(id, "Second Wind", ActionCostOption.BONUS_ACTION)
        val viewModel = sheetViewModel(id)
        advanceUntilIdle()
        val secondWind = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.features.single()

        viewModel.resources.useFeature(secondWind.id)

        assertNull(combatOf(viewModel))
        assertEquals(listOf(false), sectionsOf(viewModel).map { it.spent })
    }

    @Test
    fun `movement past speed is reported without leaving the sheet`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        viewModel.combat.startCombat()
        advanceUntilIdle()

        viewModel.combat.setMovement(35)
        advanceUntilIdle()

        assertEquals("Movement must be a multiple of 5 between 0 and 30 ft", viewModel.success().message)
    }

    private fun newWizardId() = createCharacter.execute(
        CreateCharacter.Input(
            CharacterInput("Ilse", "Human", ClassOption.WIZARD, 3, CharacterInput.AbilityScoreInput(8, 14, 12, 16, 12, 10)),
        )
    ).id

    @Test
    fun `the spells tab only shows for casters`() = runTest {
        val fighter = sheetViewModel(newCharacterId())
        val wizard = sheetViewModel(newWizardId())
        advanceUntilIdle()

        assertFalse(SheetTab.SPELLS in assertIs<CharacterSheetUiState.Success>(fighter.uiState.value).tabs)
        val wizardState = assertIs<CharacterSheetUiState.Success>(wizard.uiState.value)
        assertEquals(listOf(SheetTab.ACTIONS, SheetTab.STATS, SheetTab.SPELLS, SheetTab.GEAR, SheetTab.LOG), wizardState.tabs)
        assertEquals(13, wizardState.sheet.spellcasting?.saveDc)
        assertEquals(5, wizardState.sheet.spellcasting?.attackBonus)

        fighter.selectTab(SheetTab.SPELLS)
        advanceUntilIdle()
        assertEquals(SheetTab.ACTIONS, assertIs<CharacterSheetUiState.Success>(fighter.uiState.value).visibleTab)
    }

    @Test
    fun `spending and restoring spell slots`() = runTest {
        val viewModel = sheetViewModel(newWizardId())
        advanceUntilIdle()

        viewModel.resources.spendSlot(2)
        viewModel.resources.spendSlot(2)
        viewModel.resources.spendSlot(2)
        advanceUntilIdle()
        val spent = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.spellcasting?.slots
        assertEquals(listOf(SlotSummary(1, 4, 4), SlotSummary(2, 2, 0)), spent)

        viewModel.resources.restoreSlot(2)
        advanceUntilIdle()
        val restored = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.spellcasting?.slots
        assertEquals(SlotSummary(2, 2, 1), restored?.last())
    }

    private fun addItem(id: Uuid, input: ItemInput): Uuid {
        val output = AddItem(store).execute(AddItem.Input(id, input))
        return assertIs<AddItem.Output.Added>(output).itemId
    }

    private fun TestScope.itemsOf(viewModel: CharacterSheetViewModel): List<ItemSummary> {
        advanceUntilIdle()
        return assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.items
    }

    @Test
    fun `plus and minus change an item's count within range`() = runTest {
        val id = newCharacterId()
        val rope = addItem(id, ItemInput("Rope", 1))
        val viewModel = sheetViewModel(id)

        viewModel.items.adjust(rope, 1)
        assertEquals(2, itemsOf(viewModel).single().count)

        viewModel.items.adjust(rope, -1)
        viewModel.items.adjust(rope, -1)
        viewModel.items.adjust(rope, -1)
        assertEquals(0, itemsOf(viewModel).single().count)
    }

    @Test
    fun `using an item without healing counts it down and ticks its slot in combat`() = runTest {
        val id = newCharacterId()
        val torch = addItem(id, ItemInput("Torch", 2, ActionCostOption.BONUS_ACTION))
        val viewModel = sheetViewModel(id)
        viewModel.combat.startCombat()
        advanceUntilIdle()

        viewModel.items.use(torch)

        assertEquals(1, itemsOf(viewModel).single().count)
        assertEquals(true, combatOf(viewModel)?.bonusUsed)
    }

    @Test
    fun `items with an action cost and some left appear in the actions tab`() = runTest {
        val id = newCharacterId()
        addItem(id, ItemInput("Potion of healing", 2, ActionCostOption.ACTION, 2, 4, 2))
        addItem(id, ItemInput("Empty flask", 0, ActionCostOption.ACTION))
        addItem(id, ItemInput("Rope", 1))

        val sections = sectionsOf(sheetViewModel(id))

        assertEquals(listOf(ActionEconomy.ACTION), sections.map { it.economy })
        val row = assertIs<ActionRow.Item>(sections.single().rows.single())
        assertEquals("Potion of healing", row.item.name)
        assertEquals("2d4 + 2", row.item.healing)
        assertEquals(7, row.item.healingAverage)
    }

    private fun TestScope.logOf(viewModel: CharacterSheetViewModel): GetLog.Output.Found {
        advanceUntilIdle()
        return assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).log
    }

    @Test
    fun `the log tab lists what happened, newest first, with undo on the latest only`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        viewModel.conditions.add("Poisoned")
        advanceUntilIdle()
        viewModel.combat.startCombat()
        advanceUntilIdle()

        val log = logOf(viewModel)

        assertEquals(SheetTab.LOG, assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).tabs.last())
        val lines = log.sessions.single().lines
        assertEquals(listOf(LogEventKind.COMBAT_STARTED, LogEventKind.CONDITION_ADDED), lines.map { it.event.kind })
        assertEquals(lines.first().id, log.undoableEntryId)
    }

    @Test
    fun `undo restores the last change and says what was undone`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        viewModel.conditions.add("Poisoned")
        advanceUntilIdle()
        viewModel.conditions.add("Prone")
        advanceUntilIdle()

        viewModel.undoLast()
        advanceUntilIdle()

        val state = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value)
        assertEquals(listOf("Poisoned"), state.sheet.conditions.conditions)
        assertEquals(LogEvent(LogEventKind.CONDITION_ADDED, name = "Prone"), state.undone)
        assertEquals(1, state.log.sessions.single().lines.size)

        viewModel.clearUndone()
        assertNull(assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).undone)

        viewModel.undoLast()
        assertEquals(emptyList(), conditionsOf(viewModel).conditions)
        assertNull(logOf(viewModel).undoableEntryId)
    }

    @Test
    fun `a build edit hides undo for earlier entries`() = runTest {
        val id = newCharacterId()
        val viewModel = sheetViewModel(id)
        viewModel.conditions.add("Poisoned")
        advanceUntilIdle()

        addFeature(id, "Second Wind", ActionCostOption.BONUS_ACTION)
        viewModel.loadSheet()

        assertNull(logOf(viewModel).undoableEntryId)
    }

    @Test
    fun `spending a slot with none left says so`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Ilse", "Human", ClassOption.WIZARD, 1, defaultScores()))
        ).id
        val viewModel = sheetViewModel(id)
        advanceUntilIdle()
        repeat(3) {
            viewModel.resources.spendSlot(1)
            advanceUntilIdle()
        }
        advanceUntilIdle()

        assertEquals(NO_SLOTS_LEFT, viewModel.success().message)
        assertEquals(0, viewModel.success().sheet.spellcasting?.slots?.first()?.remaining)

        viewModel.clearMessage()
        assertNull(viewModel.success().message)
    }

    private fun CharacterSheetViewModel.success() = uiState.value as CharacterSheetUiState.Success
}
