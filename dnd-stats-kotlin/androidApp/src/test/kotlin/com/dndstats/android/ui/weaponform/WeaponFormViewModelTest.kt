package com.dndstats.android.ui.weaponform

import com.dndstats.android.ui.IoDispatcherGuard
import com.dndstats.android.ui.id
import com.dndstats.android.ui.weaponId
import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.WeaponAbilityOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.sheet.GetCharacterSheet
import com.dndstats.usecases.weapons.AddWeapon
import com.dndstats.usecases.weapons.EditWeapon
import com.dndstats.usecases.weapons.GetWeapon
import com.dndstats.usecases.weapons.PreviewAttack
import com.dndstats.usecases.weapons.WeaponInput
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class WeaponFormViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val io = IoDispatcherGuard(testDispatcher)
    private lateinit var store: InMemoryCharacterStore
    private lateinit var characterId: Uuid

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        store = InMemoryCharacterStore()
        characterId = CreateCharacter(store).execute(
            CreateCharacter.Input(CharacterInput("Aria", "Elf", ClassOption.RANGER, 2, CharacterInput.AbilityScoreInput(10, 16, 12, 10, 14, 8)))
        ).id
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        assertEquals(emptyList(), io.violations)
    }

    private fun viewModel(weaponId: Uuid? = null) = WeaponFormViewModel(
        WeaponFormUseCases(
            AddWeapon(io.guard(store)),
            EditWeapon(io.guard(store)),
            GetCharacterSheet(io.guard(store)),
            GetWeapon(io.guard(store)),
            PreviewAttack(io.guard(store)),
        ),
        characterId,
        weaponId,
        io.dispatcher,
    )

    private fun WeaponFormViewModel.fillShortbow() {
        onNameChange("Shortbow")
        onDamageTypeChange(DamageTypeOption.PIERCING)
        onAbilityChange(WeaponAbilityOption.DEXTERITY)
    }

    @Test
    fun `preview follows the fields as they change`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        assertNull(vm.uiState.value.preview)

        vm.fillShortbow()
        advanceUntilIdle()
        assertEquals(PreviewAttack.Output.Preview(5, "1d8", 3, DamageTypeOption.PIERCING), vm.uiState.value.preview)

        vm.onMagicBonusChange("1")
        advanceUntilIdle()
        assertEquals(PreviewAttack.Output.Preview(6, "1d8", 4, DamageTypeOption.PIERCING), vm.uiState.value.preview)
    }

    @Test
    fun `preview is cleared while the input is invalid`() = runTest {
        val vm = viewModel()
        vm.fillShortbow()
        advanceUntilIdle()

        vm.onNameChange("")
        advanceUntilIdle()

        assertNull(vm.uiState.value.preview)
    }

    @Test
    fun `previewing never writes to the store`() = runTest {
        val vm = viewModel()
        vm.fillShortbow()
        advanceUntilIdle()

        assertEquals(emptyList(), assertNotNull(store.get(characterId)).weapons)
        assertFalse(vm.uiState.value.saved)
    }

    @Test
    fun `add mode loads the character name for the preview`() = runTest {
        val vm = viewModel()
        assertNull(vm.uiState.value.characterName)
        advanceUntilIdle()

        assertEquals("Aria", vm.uiState.value.characterName)
    }

    @Test
    fun `edit mode loads the character name with the weapon`() = runTest {
        val weaponId = AddWeapon(store).execute(
            AddWeapon.Input(characterId, WeaponInput("Longsword", 1, 8, DamageTypeOption.SLASHING, WeaponAbilityOption.STRENGTH, 1, true))
        ).weaponId

        val vm = viewModel(weaponId)
        advanceUntilIdle()

        assertEquals("Aria", vm.uiState.value.characterName)
        assertEquals("Longsword", vm.uiState.value.name)
    }

    @Test
    fun `unknown character leaves the name empty`() = runTest {
        characterId = Uuid.random()

        val vm = viewModel()
        advanceUntilIdle()

        assertNull(vm.uiState.value.characterName)
    }

    @Test
    fun `edit mode previews the saved weapon`() = runTest {
        val weaponId = AddWeapon(store).execute(
            AddWeapon.Input(characterId, WeaponInput("Longsword", 1, 8, DamageTypeOption.SLASHING, WeaponAbilityOption.STRENGTH, 1, true))
        ).weaponId

        val vm = viewModel(weaponId)
        advanceUntilIdle()

        assertEquals(PreviewAttack.Output.Preview(3, "1d8", 1, DamageTypeOption.SLASHING), vm.uiState.value.preview)
    }

    @Test
    fun `submitting a valid new weapon saves it`() = runTest {
        val vm = viewModel()
        vm.onNameChange("Shortbow")
        vm.onDiceCountChange("1")
        vm.onDieSizeChange(6)
        vm.onDamageTypeChange(DamageTypeOption.PIERCING)
        vm.onAbilityChange(WeaponAbilityOption.DEXTERITY)
        vm.onMagicBonusChange("2")
        vm.onProficientChange(false)

        vm.submit()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.saved)
        val weapon = assertNotNull(store.get(characterId)).weapons.single()
        assertEquals("Shortbow", weapon.name.value)
        assertEquals("1d6", weapon.damageDice.toString())
        assertEquals(2, weapon.magicBonus)
        assertFalse(weapon.proficient)
    }

    @Test
    fun `invalid input shows validation errors and does not save`() = runTest {
        val vm = viewModel()
        vm.onDiceCountChange("abc")
        vm.onMagicBonusChange("")

        vm.submit()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.saved)
        assertTrue(state.validationErrors.any { it.contains("name", ignoreCase = true) })
        assertTrue(state.validationErrors.any { it.contains("dice", ignoreCase = true) })
        assertTrue(state.validationErrors.any { it.contains("Damage type") })
        assertTrue(state.validationErrors.any { it.contains("Magic bonus") })
        assertTrue(assertNotNull(store.get(characterId)).weapons.isEmpty())
    }

    @Test
    fun `edit mode pre-fills the form and saves changes`() = runTest {
        val weaponId = AddWeapon(store).execute(
            AddWeapon.Input(characterId, WeaponInput("Longsword", 1, 8, DamageTypeOption.SLASHING, WeaponAbilityOption.STRENGTH, 1, true))
        ).weaponId

        val vm = viewModel(weaponId)
        advanceUntilIdle()
        val loaded = vm.uiState.value
        assertTrue(loaded.isEdit)
        assertEquals("Longsword", loaded.name)
        assertEquals(8, loaded.dieSize)
        assertEquals(DamageTypeOption.SLASHING, loaded.damageType)
        assertEquals("1", loaded.magicBonus)

        vm.onNameChange("Greatsword")
        vm.onDiceCountChange("2")
        vm.onDieSizeChange(6)
        vm.submit()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.saved)
        val weapon = assertNotNull(store.get(characterId)).weapons.single()
        assertEquals(weaponId, weapon.id)
        assertEquals("Greatsword", weapon.name.value)
        assertEquals("2d6", weapon.damageDice.toString())
    }

    @Test
    fun `edit mode with unknown weapon reports it`() = runTest {
        val vm = viewModel(Uuid.random())
        advanceUntilIdle()

        assertEquals(listOf("Weapon not found"), vm.uiState.value.validationErrors)
    }
}
