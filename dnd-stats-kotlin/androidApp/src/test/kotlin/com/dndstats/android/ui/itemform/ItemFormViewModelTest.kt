package com.dndstats.android.ui.itemform

import com.dndstats.android.ui.IoDispatcherGuard
import com.dndstats.android.ui.id
import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.items.AddItem
import com.dndstats.usecases.items.DeleteItem
import com.dndstats.usecases.items.EditItem
import com.dndstats.usecases.items.GetItem
import com.dndstats.usecases.items.ItemInput
import com.dndstats.usecases.items.PreviewItem
import com.dndstats.usecases.sheet.GetCharacterSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class ItemFormViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val io = IoDispatcherGuard(testDispatcher)
    private lateinit var store: InMemoryCharacterStore
    private lateinit var characterId: Uuid

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        store = InMemoryCharacterStore()
        characterId = CreateCharacter(store).execute(
            CreateCharacter.Input(CharacterInput("Brakka", "Dwarf", ClassOption.FIGHTER, 5, CharacterInput.AbilityScoreInput(16, 12, 15, 10, 13, 8)))
        ).id
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        assertEquals(emptyList(), io.violations)
    }

    private fun viewModel(itemId: Uuid? = null) = ItemFormViewModel(
        ItemFormUseCases(
            AddItem(io.guard(store)),
            EditItem(io.guard(store)),
            DeleteItem(io.guard(store)),
            PreviewItem(),
            GetItem(io.guard(store)),
        ),
        characterId,
        itemId,
        io.dispatcher,
    )

    private fun items() =
        assertIs<GetCharacterSheet.Output.Found>(GetCharacterSheet(store).execute(GetCharacterSheet.Input(characterId))).sheet.items

    private fun existingPotion(): Uuid = (
        AddItem(store).execute(AddItem.Input(characterId, ItemInput("Potion of healing", 2, ActionCostOption.ACTION, 2, 4, 2)))
            as AddItem.Output.Added
        ).itemId

    @Test
    fun `adding a healing item previews and saves it`() = runTest {
        val vm = viewModel()
        vm.onNameChange("Potion of healing")
        vm.onCountChange("3")
        vm.onActionCostChange(ActionCostOption.ACTION)
        vm.onHealsChange(true)
        vm.onHealingDiceCountChange("2")
        vm.onHealingDieSizeChange(4)
        vm.onHealingBonusChange("2")
        advanceUntilIdle()
        assertEquals(PreviewItem.Output.Preview("2d4 + 2", 7), vm.uiState.value.preview)

        vm.submit()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.saved)
        val item = items().single()
        assertEquals(3, item.count)
        assertEquals(ActionCostOption.ACTION, item.actionCost)
        assertEquals("2d4 + 2", item.healing)
    }

    @Test
    fun `an item with no action cost and no healing is fine`() = runTest {
        val vm = viewModel()
        vm.onNameChange("Rope")
        vm.submit()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.saved)
        assertNull(items().single().actionCost)
        assertNull(items().single().healing)
    }

    @Test
    fun `invalid input shows every error`() = runTest {
        val vm = viewModel()
        vm.onCountChange("1000")
        vm.submit()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.saved)
        assertEquals(listOf("Item name is required", "Count must be between 0 and 999"), vm.uiState.value.validationErrors)
    }

    @Test
    fun `editing pre-fills the form and saves changes`() = runTest {
        val vm = viewModel(existingPotion())
        advanceUntilIdle()
        assertEquals("Potion of healing", vm.uiState.value.name)
        assertTrue(vm.uiState.value.heals)
        assertEquals("2", vm.uiState.value.healingBonus)

        vm.onCountChange("5")
        vm.submit()
        advanceUntilIdle()

        assertEquals(5, items().single().count)
    }

    @Test
    fun `deleting removes the item`() = runTest {
        val vm = viewModel(existingPotion())
        advanceUntilIdle()

        vm.delete()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.saved)
        assertEquals(emptyList(), items())
    }

    @Test
    fun `editing an unknown item reports it`() = runTest {
        val vm = viewModel(Uuid.random())
        advanceUntilIdle()

        assertEquals(listOf("Item not found"), vm.uiState.value.validationErrors)
    }
}
