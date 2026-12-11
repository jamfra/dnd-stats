package com.dndstats.android.ui.hitpoints

import com.dndstats.android.ui.IoDispatcherGuard
import com.dndstats.android.ui.id
import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.items.AddItem
import com.dndstats.usecases.items.ItemInput
import com.dndstats.usecases.items.UseItem
import com.dndstats.usecases.play.GainTemporaryHitPoints
import com.dndstats.usecases.play.Heal
import com.dndstats.usecases.play.HitPointChange
import com.dndstats.usecases.play.PreviewHitPoints
import com.dndstats.usecases.play.TakeDamage
import com.dndstats.usecases.sheet.GetCharacterSheet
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class HitPointFormViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val io = IoDispatcherGuard(testDispatcher)
    private lateinit var store: InMemoryCharacterStore
    private lateinit var characterId: Uuid

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        store = InMemoryCharacterStore()
        characterId = CreateCharacter(store).execute(
            CreateCharacter.Input(CharacterInput("Aria", "Human", ClassOption.PALADIN, 1, CharacterInput.AbilityScoreInput(15, 8, 13, 10, 12, 14)))
        ).id
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        assertEquals(emptyList(), io.violations)
    }

    private fun viewModel(change: HitPointChange, item: HealingItem? = null) = HitPointFormViewModel(
        HitPointUseCases(
            TakeDamage(io.guard(store)),
            Heal(io.guard(store)),
            GainTemporaryHitPoints(io.guard(store)),
            PreviewHitPoints(io.guard(store)),
            UseItem(io.guard(store)),
        ),
        characterId,
        change,
        item,
        io.dispatcher,
    )

    private fun hitPoints(): Triple<Int, Int, Int> {
        val sheet = assertIs<GetCharacterSheet.Output.Found>(GetCharacterSheet(store).execute(GetCharacterSheet.Input(characterId))).sheet
        return Triple(sheet.currentHitpoints, sheet.hitpoints, sheet.temporaryHitpoints)
    }

    private fun TestScope.applyAmount(vm: HitPointFormViewModel, amount: String) {
        vm.onAmountChange(amount)
        vm.apply()
        advanceUntilIdle()
    }

    @Test
    fun `damage is applied and the form reports it`() = runTest {
        val vm = viewModel(HitPointChange.DAMAGE)

        applyAmount(vm, "4")

        assertTrue(vm.uiState.value.applied)
        assertEquals(Triple(7, 11, 0), hitPoints())
    }

    @Test
    fun `healing is applied up to max`() = runTest {
        applyAmount(viewModel(HitPointChange.DAMAGE), "6")
        val vm = viewModel(HitPointChange.HEALING)

        applyAmount(vm, "20")

        assertTrue(vm.uiState.value.applied)
        assertEquals(Triple(11, 11, 0), hitPoints())
    }

    @Test
    fun `the heal form can switch to temporary hit points`() = runTest {
        val vm = viewModel(HitPointChange.HEALING)
        vm.onChangeTypeChange(HitPointChange.TEMPORARY_HIT_POINTS)

        applyAmount(vm, "5")

        assertTrue(vm.uiState.value.applied)
        assertEquals(Triple(11, 11, 5), hitPoints())
    }

    @Test
    fun `an invalid amount shows an error and changes nothing`() = runTest {
        val vm = viewModel(HitPointChange.DAMAGE)

        applyAmount(vm, "0")
        assertFalse(vm.uiState.value.applied)
        assertEquals(listOf("Enter a whole number of 1 or more"), vm.uiState.value.validationErrors)

        applyAmount(vm, "abc")
        assertEquals(listOf("Enter a whole number of 1 or more"), vm.uiState.value.validationErrors)
        assertEquals(Triple(11, 11, 0), hitPoints())
    }

    @Test
    fun `typing clears the previous error`() = runTest {
        val vm = viewModel(HitPointChange.DAMAGE)
        applyAmount(vm, "0")

        vm.onAmountChange("3")

        assertEquals(emptyList(), vm.uiState.value.validationErrors)
    }

    @Test
    fun `preview shows the effect before applying`() = runTest {
        applyAmount(viewModel(HitPointChange.TEMPORARY_HIT_POINTS), "3")
        val damage = viewModel(HitPointChange.DAMAGE)

        damage.onAmountChange("5")
        advanceUntilIdle()
        assertEquals("11 → 9 · temp 3 → 0", damage.uiState.value.preview)

        val heal = viewModel(HitPointChange.HEALING)
        heal.onAmountChange("2")
        advanceUntilIdle()
        assertEquals("11 → 11", heal.uiState.value.preview)

        heal.onChangeTypeChange(HitPointChange.TEMPORARY_HIT_POINTS)
        advanceUntilIdle()
        assertEquals("temp 3 → 3", heal.uiState.value.preview)
        assertEquals(Triple(11, 11, 3), hitPoints())
    }

    @Test
    fun `preview is cleared for an invalid amount`() = runTest {
        val vm = viewModel(HitPointChange.DAMAGE)
        vm.onAmountChange("4")
        advanceUntilIdle()

        vm.onAmountChange("")
        advanceUntilIdle()

        assertNull(vm.uiState.value.preview)
    }

    @Test
    fun `using a healing item starts at its average and heals by what was rolled`() = runTest {
        val potionId = (
            AddItem(store).execute(AddItem.Input(characterId, ItemInput("Potion of healing", 2, ActionCostOption.ACTION, 2, 4, 2)))
                as AddItem.Output.Added
            ).itemId
        applyAmount(viewModel(HitPointChange.DAMAGE), "9")
        val vm = viewModel(HitPointChange.HEALING, HealingItem(potionId, "Potion of healing", 7))
        advanceUntilIdle()
        assertEquals("7", vm.uiState.value.amount)
        assertEquals("Potion of healing", vm.uiState.value.itemName)
        assertEquals("2 → 9", vm.uiState.value.preview)

        applyAmount(vm, "5")

        assertTrue(vm.uiState.value.applied)
        assertEquals(Triple(7, 11, 0), hitPoints())
        val potion = assertIs<GetCharacterSheet.Output.Found>(GetCharacterSheet(store).execute(GetCharacterSheet.Input(characterId)))
            .sheet.items.single()
        assertEquals(1, potion.count)
    }
}
