package com.dndstats.android.ui.featureform

import com.dndstats.android.ui.IoDispatcherGuard
import com.dndstats.android.ui.id
import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.usecases.AddFeature
import com.dndstats.usecases.CharacterInput
import com.dndstats.usecases.CreateCharacter
import com.dndstats.usecases.DeleteFeature
import com.dndstats.usecases.EditFeature
import com.dndstats.usecases.FeatureInput
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.GetFeature
import com.dndstats.usecases.PreviewFeature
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
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class FeatureFormViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val io = IoDispatcherGuard(testDispatcher)
    private lateinit var store: InMemoryCharacterStore
    private lateinit var characterId: Uuid

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        store = InMemoryCharacterStore()
        characterId = CreateCharacter(store).execute(
            CreateCharacter.Input(CharacterInput("Brakka", "Dwarf", "Fighter", 5, CharacterInput.AbilityScoreInput(16, 12, 15, 10, 13, 8)))
        ).id
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        assertEquals(emptyList(), io.violations)
    }

    private fun viewModel(featureId: Uuid? = null) = FeatureFormViewModel(
        FeatureFormUseCases(
            AddFeature(io.guard(store)),
            EditFeature(io.guard(store)),
            DeleteFeature(io.guard(store)),
            PreviewFeature(io.guard(store)),
            GetCharacterSheet(io.guard(store)),
            GetFeature(io.guard(store)),
        ),
        characterId,
        featureId,
        io.dispatcher,
    )

    private fun features() =
        assertIs<GetCharacterSheet.Output.Found>(GetCharacterSheet(store).execute(GetCharacterSheet.Input(characterId))).sheet.features

    private fun existingFeature(): Uuid = (
        AddFeature(store).execute(AddFeature.Input(characterId, FeatureInput("Action Surge", "Free", "Fixed", 1, "", "Short rest")))
            as AddFeature.Output.Added
        ).featureId

    @Test
    fun `adding a feature saves it`() = runTest {
        val vm = viewModel()
        vm.onNameChange("Second Wind")
        vm.onActionCostChange("Bonus action")
        vm.onFixedUsesChange("1")
        vm.submit()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.saved)
        val feature = features().single()
        assertEquals("Second Wind", feature.name)
        assertEquals("Bonus action", feature.actionCost)
    }

    @Test
    fun `the preview shows uses for this character`() = runTest {
        val vm = viewModel()
        vm.onNameChange("Indomitable")
        vm.onUsesChange("Level")
        vm.onRechargeChange("Long rest")
        advanceUntilIdle()

        assertEquals("Brakka", vm.uiState.value.characterName)
        assertEquals(PreviewFeature.Output.Preview(5, "Long rest"), vm.uiState.value.preview)

        vm.onUsesChange("Ability modifier")
        vm.onAbilityChange("Charisma")
        advanceUntilIdle()
        assertEquals(PreviewFeature.Output.Preview(1, "Long rest"), vm.uiState.value.preview)
    }

    @Test
    fun `invalid input shows every error and saves nothing`() = runTest {
        val vm = viewModel()
        vm.onFixedUsesChange("0")
        vm.submit()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.saved)
        assertEquals(listOf("Feature name is required", "Uses must be between 1 and 20"), vm.uiState.value.validationErrors)
        assertEquals(emptyList(), features())
    }

    @Test
    fun `editing pre-fills the form and saves changes`() = runTest {
        val featureId = existingFeature()
        val vm = viewModel(featureId)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isEdit)
        assertEquals("Action Surge", vm.uiState.value.name)
        assertEquals("Free", vm.uiState.value.actionCost)

        vm.onFixedUsesChange("2")
        vm.submit()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.saved)
        assertEquals(2, features().single().maxUses)
    }

    @Test
    fun `deleting removes the feature`() = runTest {
        val vm = viewModel(existingFeature())
        advanceUntilIdle()

        vm.delete()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.saved)
        assertEquals(emptyList(), features())
    }

    @Test
    fun `editing an unknown feature reports it`() = runTest {
        val vm = viewModel(Uuid.random())
        advanceUntilIdle()

        assertEquals(listOf("Feature not found"), vm.uiState.value.validationErrors)
    }
}
