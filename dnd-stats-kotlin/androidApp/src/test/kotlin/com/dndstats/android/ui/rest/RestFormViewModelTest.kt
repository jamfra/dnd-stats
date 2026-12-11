package com.dndstats.android.ui.rest

import com.dndstats.android.ui.IoDispatcherGuard
import com.dndstats.android.ui.fixedFeature
import com.dndstats.android.ui.id
import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.features.AddFeature
import com.dndstats.usecases.features.UseFeature
import com.dndstats.usecases.play.TakeDamage
import com.dndstats.usecases.rest.LongRest
import com.dndstats.usecases.rest.PreviewRest
import com.dndstats.usecases.rest.RestKind
import com.dndstats.usecases.rest.ShortRest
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
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class RestFormViewModelTest {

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
        TakeDamage(store).execute(TakeDamage.Input(characterId, 21))
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        assertEquals(emptyList(), io.violations)
    }

    private fun viewModel() = RestFormViewModel(
        RestUseCases(
            ShortRest(io.guard(store)),
            LongRest(io.guard(store)),
            PreviewRest(io.guard(store)),
            GetCharacterSheet(io.guard(store))
        ),
        characterId,
        io.dispatcher,
    )

    private fun sheet() = assertIs<GetCharacterSheet.Output.Found>(
        GetCharacterSheet(store).execute(GetCharacterSheet.Input(characterId))
    ).sheet

    @Test
    fun `the sheet knows the hit die and constitution modifier`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(10, vm.uiState.value.hitDieSize)
        assertEquals(5, vm.uiState.value.hitDiceRemaining)
        assertEquals(2, vm.uiState.value.constitutionModifier)
        assertEquals(6, vm.uiState.value.averageRoll)
        assertEquals(23, vm.uiState.value.preview?.hitPointsBefore)
    }

    @Test
    fun `adding rolls previews the healing for each die`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.spendHitDie()
        vm.onRollChange(0, "6")
        vm.spendHitDie()
        vm.onRollChange(1, "3")
        advanceUntilIdle()

        assertEquals(listOf(8, 5), vm.uiState.value.preview?.hitDieHealing)
        assertEquals(36, vm.uiState.value.preview?.hitPointsAfter)
        assertEquals(2, vm.uiState.value.preview?.hitDiceSpent)
    }

    @Test
    fun `no more dice can be added than are left`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        repeat(7) { vm.spendHitDie() }

        assertEquals(5, vm.uiState.value.rolls.size)
        assertFalse(vm.uiState.value.canSpendHitDie)
    }

    @Test
    fun `an invalid roll is reported and nothing changes`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.spendHitDie()
        vm.onRollChange(0, "12")

        vm.confirm()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.rested)
        assertEquals(listOf("Hit die 1 must be between 1 and 10"), vm.uiState.value.validationErrors)
        assertEquals(23, sheet().currentHitpoints)
    }

    @Test
    fun `confirming a short rest heals and spends the dice`() = runTest {
        val featureId = (
            AddFeature(
                store
            ).execute(AddFeature.Input(characterId, fixedFeature("Second Wind", ActionCostOption.BONUS_ACTION)))
                as AddFeature.Output.Added
            ).featureId
        UseFeature(store).execute(UseFeature.Input(characterId, featureId))
        val vm = viewModel()
        advanceUntilIdle()
        vm.spendHitDie()
        vm.onRollChange(0, "4")
        advanceUntilIdle()
        assertEquals(listOf("Second Wind"), vm.uiState.value.preview?.featuresRecovered)

        vm.confirm()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.rested)
        assertEquals(29, sheet().currentHitpoints)
        assertEquals(4, sheet().hitDice.remaining)
        assertEquals(1, sheet().features.single().remainingUses)
    }

    @Test
    fun `confirming a long rest restores hit points`() = runTest {
        val vm = viewModel()
        vm.onKindChange(RestKind.LONG)
        advanceUntilIdle()
        assertEquals(44, vm.uiState.value.preview?.hitPointsAfter)

        vm.confirm()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.rested)
        assertEquals(44, sheet().currentHitpoints)
    }
}
