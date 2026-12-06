package com.dndstats.android.ui.charactersheet

import com.dndstats.android.ui.IoDispatcherGuard
import com.dndstats.android.ui.id
import com.dndstats.android.ui.weaponId
import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.usecases.AddWeapon
import com.dndstats.usecases.CharacterInput
import com.dndstats.usecases.CreateCharacter
import com.dndstats.usecases.DeleteWeapon
import com.dndstats.usecases.EquipWeapon
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.UnequipWeapon
import com.dndstats.usecases.WeaponInput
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

    private fun defaultScores() = CharacterInput.AbilityScoreInput(15, 13, 14, 10, 12, 8)

    @Test
    fun `loadSheet populates Success state for existing character`() = runTest {
        val output = createCharacter.execute(
            CreateCharacter.Input(CharacterInput("Thorin", "Dwarf", "Fighter", 3, defaultScores()))
        )
        val viewModel =
            CharacterSheetViewModel(
                GetCharacterSheet(io.guard(store)),
                DeleteWeapon(io.guard(store)),
                EquipWeapon(io.guard(store)),
                UnequipWeapon(io.guard(store)),
                output.id,
                io.dispatcher
            )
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
            CharacterSheetViewModel(
                GetCharacterSheet(io.guard(store)),
                DeleteWeapon(io.guard(store)),
                EquipWeapon(io.guard(store)),
                UnequipWeapon(io.guard(store)),
                Uuid.NIL,
                io.dispatcher
            )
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
            CharacterSheetViewModel(
                GetCharacterSheet(io.guard(store)),
                DeleteWeapon(io.guard(store)),
                EquipWeapon(io.guard(store)),
                UnequipWeapon(io.guard(store)),
                id,
                io.dispatcher
            )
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
            CharacterSheetViewModel(
                GetCharacterSheet(io.guard(store)),
                DeleteWeapon(io.guard(store)),
                EquipWeapon(io.guard(store)),
                UnequipWeapon(io.guard(store)),
                id,
                io.dispatcher
            )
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
            CharacterSheetViewModel(
                GetCharacterSheet(io.guard(store)),
                DeleteWeapon(io.guard(store)),
                EquipWeapon(io.guard(store)),
                UnequipWeapon(io.guard(store)),
                id,
                io.dispatcher
            )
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
            CharacterSheetViewModel(
                GetCharacterSheet(io.guard(store)),
                DeleteWeapon(io.guard(store)),
                EquipWeapon(io.guard(store)),
                UnequipWeapon(io.guard(store)),
                id,
                io.dispatcher
            )
        advanceUntilIdle()

        viewModel.requestDeleteWeapon(axeId)
        viewModel.cancelDeleteWeapon()
        advanceUntilIdle()

        val state = assertIs<CharacterSheetUiState.Success>(viewModel.uiState.value)
        assertNull(state.pendingDeleteWeapon)
        assertTrue(assertNotNull(store.get(id)).weapons().isNotEmpty())
    }

    private fun sheetViewModel(id: Uuid) = CharacterSheetViewModel(
        GetCharacterSheet(io.guard(store)),
        DeleteWeapon(io.guard(store)),
        EquipWeapon(io.guard(store)),
        UnequipWeapon(io.guard(store)),
        id,
        io.dispatcher,
    )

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
}
