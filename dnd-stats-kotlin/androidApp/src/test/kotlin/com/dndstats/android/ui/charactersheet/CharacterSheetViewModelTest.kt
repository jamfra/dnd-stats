package com.dndstats.android.ui.charactersheet

import com.dndstats.android.ui.IoDispatcherGuard
import com.dndstats.android.ui.id
import com.dndstats.android.ui.weaponId
import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.usecases.ActiveConditions
import com.dndstats.usecases.AddCondition
import com.dndstats.usecases.AddFeature
import com.dndstats.usecases.AddWeapon
import com.dndstats.usecases.CharacterInput
import com.dndstats.usecases.CreateCharacter
import com.dndstats.usecases.DeleteWeapon
import com.dndstats.usecases.EquipWeapon
import com.dndstats.usecases.FeatureInput
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.RemoveCondition
import com.dndstats.usecases.RestoreFeatureUse
import com.dndstats.usecases.SetExhaustionLevel
import com.dndstats.usecases.StartConcentrating
import com.dndstats.usecases.StopConcentrating
import com.dndstats.usecases.UnequipWeapon
import com.dndstats.usecases.UseFeature
import com.dndstats.usecases.WeaponInput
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
            DeleteWeapon(io.guard(store)),
            EquipWeapon(io.guard(store)),
            UnequipWeapon(io.guard(store)),
            ConditionUseCases(
                AddCondition(io.guard(store)),
                RemoveCondition(io.guard(store)),
                SetExhaustionLevel(io.guard(store)),
                StartConcentrating(io.guard(store)),
                StopConcentrating(io.guard(store)),
            ),
            FeatureUseCases(UseFeature(io.guard(store)), RestoreFeatureUse(io.guard(store))),
        ),
        id,
        io.dispatcher,
    )

    private fun defaultScores() = CharacterInput.AbilityScoreInput(15, 13, 14, 10, 12, 8)

    @Test
    fun `loadSheet populates Success state for existing character`() = runTest {
        val output = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", "Fighter", 3, defaultScores()))
        )
        val viewModel =
            sheetViewModel(output.id)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertIs<CharacterSheetUiState.Success>(state)
        assertEquals("Thorin", state.sheet.name)
        assertEquals("Dwarf", state.sheet.species)
        assertEquals("Fighter", state.sheet.characterClass)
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
        AddWeapon.Input(characterId, WeaponInput(name, 1, 8, "slashing", "Strength", 0, true))
    ).weaponId

    @Test
    fun `sheet lists the character's weapons`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", "Fighter", 3, defaultScores()))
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
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", "Fighter", 3, defaultScores()))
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
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", "Fighter", 3, defaultScores()))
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
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", "Fighter", 3, defaultScores()))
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
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", "Fighter", 3, defaultScores()))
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
        assertTrue(assertNotNull(store.get(id)).weapons().isNotEmpty())
    }

    @Test
    fun `equipping a weapon shows its attack and damage`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", "Fighter", 3, defaultScores()))
        ).id
        val axeId = addWeapon(id, "Axe")
        val viewModel = sheetViewModel(id)
        advanceUntilIdle()

        viewModel.equip(axeId)
        advanceUntilIdle()

        val equipped = assertNotNull(assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.equipped)
        assertEquals("Axe", equipped.name)
        assertEquals(4, equipped.attackBonus)
        assertEquals(2, equipped.damageBonus)
    }

    @Test
    fun `unequipping clears the equipped weapon`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", "Fighter", 3, defaultScores()))
        ).id
        val axeId = addWeapon(id, "Axe")
        val viewModel = sheetViewModel(id)
        advanceUntilIdle()
        viewModel.equip(axeId)
        advanceUntilIdle()

        viewModel.unequip()
        advanceUntilIdle()

        assertNull(assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.equipped)
    }

    @Test
    fun `equipping a weapon that no longer exists reports it`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", "Fighter", 3, defaultScores()))
        ).id
        val viewModel = sheetViewModel(id)
        advanceUntilIdle()

        viewModel.equip(Uuid.random())
        advanceUntilIdle()

        assertEquals(CharacterSheetUiState.Error("Weapon not found"), viewModel.uiState.value)
    }

    private fun TestScope.conditionsOf(viewModel: CharacterSheetViewModel): ActiveConditions {
        advanceUntilIdle()
        return assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.conditions
    }

    private fun CharacterSheetViewModel.conditionsState() =
        assertIs<CharacterSheetUiState.Success>(uiState.value).conditions

    private fun newCharacterId() = createCharacter.execute(
        CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", "Fighter", 3, defaultScores()))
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
    fun `removing a condition offers undo, which restores it`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        viewModel.conditions.add("Prone")
        advanceUntilIdle()

        viewModel.conditions.remove(ConditionChip.Condition("Prone"))
        assertEquals(emptyList(), conditionsOf(viewModel).conditions)
        assertEquals(ConditionChip.Condition("Prone"), viewModel.conditionsState().removed)

        viewModel.conditions.undo(ConditionChip.Condition("Prone"))
        assertEquals(listOf("Prone"), conditionsOf(viewModel).conditions)
        assertNull(viewModel.conditionsState().removed)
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

        viewModel.conditions.undo(ConditionChip.Exhaustion(3))
        assertEquals(3, conditionsOf(viewModel).exhaustionLevel)
    }

    @Test
    fun `concentrating with and without a label`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())

        viewModel.conditions.startConcentrating(" Bless ")
        assertEquals(listOf("Concentrating: Bless"), conditionsOf(viewModel).labels)

        viewModel.conditions.remove(ConditionChip.Concentration("Bless"))
        assertFalse(conditionsOf(viewModel).concentrating)
        viewModel.conditions.undo(ConditionChip.Concentration("Bless"))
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
            AddFeature(store).execute(AddFeature.Input(id, FeatureInput("Second Wind", "Bonus action", "Fixed", 2, "", "Short rest")))
                as AddFeature.Output.Added
            ).featureId
        val viewModel = sheetViewModel(id)
        advanceUntilIdle()

        viewModel.useFeature(featureId)
        viewModel.useFeature(featureId)
        viewModel.useFeature(featureId)
        advanceUntilIdle()
        val spent = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.features.single()
        assertEquals(0, spent.remainingUses)

        viewModel.restoreFeatureUse(featureId)
        advanceUntilIdle()
        val restored = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value).sheet.features.single()
        assertEquals(1, restored.remainingUses)
        assertEquals(2, restored.maxUses)
    }

    @Test
    fun `using a feature that no longer exists reports it`() = runTest {
        val viewModel = sheetViewModel(newCharacterId())
        advanceUntilIdle()

        viewModel.useFeature(Uuid.random())
        advanceUntilIdle()

        assertEquals(CharacterSheetUiState.Error("Feature not found"), viewModel.uiState.value)
    }
}
