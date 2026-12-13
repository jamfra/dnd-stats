package com.dndstats.android.ui.characterform

import com.dndstats.android.ui.IoDispatcherGuard
import com.dndstats.android.ui.id
import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.usecases.AbilityOption
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.character.EditCharacter
import com.dndstats.usecases.character.PreviewCharacter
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class CharacterFormViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val io = IoDispatcherGuard(testDispatcher)
    private lateinit var store: InMemoryCharacterStore
    private lateinit var createCharacter: CreateCharacter
    private lateinit var editCharacter: EditCharacter

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        store = InMemoryCharacterStore()
        createCharacter = CreateCharacter(store)
        editCharacter = EditCharacter(store)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        assertEquals(emptyList(), io.violations)
    }

    private fun buildViewModel(editId: Uuid? = null) =
        CharacterFormViewModel(
            CreateCharacter(io.guard(store)),
            EditCharacter(io.guard(store)),
            GetCharacterSheet(io.guard(store)),
            PreviewCharacter(),
            editId,
            io.dispatcher,
        )

    private fun CharacterFormViewModel.fillValidForm(
        name: String = "Bilbo",
        species: String = "Hobbit",
        characterClass: ClassOption? = ClassOption.ROGUE,
        level: String = "4",
    ) {
        onNameChange(name)
        onSpeciesChange(species)
        characterClass?.let(::onClassChange)
        onLevelChange(level)
        onAbilityScoreChange(Ability.STRENGTH, "10")
        onAbilityScoreChange(Ability.DEXTERITY, "16")
        onAbilityScoreChange(Ability.CONSTITUTION, "12")
        onAbilityScoreChange(Ability.INTELLIGENCE, "14")
        onAbilityScoreChange(Ability.WISDOM, "13")
        onAbilityScoreChange(Ability.CHARISMA, "11")
    }

    @Test
    fun `hints follow the inputs`() = runTest {
        val viewModel = buildViewModel()
        viewModel.fillValidForm()
        advanceUntilIdle()

        val preview = assertNotNull(viewModel.uiState.value.preview)
        assertEquals(8, preview.hitDie)
        assertEquals(listOf(AbilityOption.DEXTERITY, AbilityOption.INTELLIGENCE), preview.savingThrowProficiencies)
        assertEquals(3, preview.modifiers["dexterity"])
        assertEquals(13, preview.calculatedArmourClass)
        assertEquals(27, preview.hitpoints)
        assertEquals(2, preview.proficiencyBonus)

        viewModel.onAbilityScoreChange(Ability.DEXTERITY, "18")
        advanceUntilIdle()

        assertEquals(4, viewModel.uiState.value.preview?.modifiers?.get("dexterity"))
        assertEquals(14, viewModel.uiState.value.preview?.calculatedArmourClass)
    }

    @Test
    fun `hints keep the valid parts while other input is invalid`() = runTest {
        val viewModel = buildViewModel()
        viewModel.fillValidForm(characterClass = null)
        advanceUntilIdle()

        val preview = assertNotNull(viewModel.uiState.value.preview)
        assertNull(preview.hitDie)
        assertNull(preview.hitpoints)
        assertEquals(3, preview.modifiers["dexterity"])
    }

    @Test
    fun `typing an override switches it on and switching it off falls back to the calculated armour class`() = runTest {
        val viewModel = buildViewModel()
        viewModel.fillValidForm()
        viewModel.onArmourClassOverrideChange("17")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.overrideArmourClass)
        assertEquals(17, viewModel.uiState.value.preview?.armourClass)

        viewModel.onOverrideArmourClassChange(false)
        advanceUntilIdle()

        assertEquals("", viewModel.uiState.value.armourClassOverride)
        assertEquals(13, viewModel.uiState.value.preview?.armourClass)
        viewModel.submit()
        advanceUntilIdle()
        val id = assertNotNull(viewModel.uiState.value.submittedId)
        assertNull(assertNotNull(store.get(id)).details.armourClassOverride)
    }

    @Test
    fun `create saves the armour class override`() = runTest {
        val viewModel = buildViewModel()
        viewModel.fillValidForm()
        viewModel.onArmourClassOverrideChange("17")
        viewModel.submit()
        advanceUntilIdle()

        val id = assertNotNull(viewModel.uiState.value.submittedId)
        assertEquals(17, assertNotNull(store.get(id)).details.armourClassOverride)
    }

    @Test
    fun `non-numeric armour class override is reported rather than ignored`() = runTest {
        val viewModel = buildViewModel()
        viewModel.fillValidForm()
        viewModel.onArmourClassOverrideChange("abc")
        viewModel.submit()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.submittedId)
        assertEquals(listOf("Armour class override must be between 1 and 30"), viewModel.uiState.value.validationErrors)
    }

    @Test
    fun `submit with valid input creates character and sets submittedId`() = runTest {
        val viewModel = buildViewModel()
        viewModel.fillValidForm()
        viewModel.submit()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.submittedId)
        assertTrue(state.validationErrors.isEmpty())
    }

    @Test
    fun `submit with blank name produces validation error`() = runTest {
        val viewModel = buildViewModel()
        viewModel.fillValidForm(name = "")
        viewModel.submit()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.submittedId)
        assertTrue(state.validationErrors.any { it.contains("Name") })
    }

    @Test
    fun `submit with invalid class produces validation error`() = runTest {
        val viewModel = buildViewModel()
        viewModel.fillValidForm(characterClass = null)
        viewModel.submit()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.submittedId)
        assertTrue(state.validationErrors.any { it.contains("Class") })
    }

    @Test
    fun `submit with out-of-range level produces validation error`() = runTest {
        val viewModel = buildViewModel()
        viewModel.fillValidForm(level = "21")
        viewModel.submit()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.submittedId)
        assertTrue(state.validationErrors.any { it.contains("Level") })
    }

    @Test
    fun `submit in edit mode updates existing character`() = runTest {
        // First create a character
        val created = createCharacter.execute(
            CreateCharacter.Input(
                CharacterInput(
                    name = "Sauron",
                    species = "Maia",
                    characterClass = ClassOption.WARLOCK,
                    level = 20,
                    abilityScores = CharacterInput.AbilityScoreInput(20, 14, 20, 20, 16, 20)
                )
            )
        )
        val id = created.id

        val viewModel = buildViewModel(editId = id)
        advanceUntilIdle()
        viewModel.fillValidForm(name = "Reformed Sauron", characterClass = ClassOption.WARLOCK, level = "19")
        viewModel.submit()
        advanceUntilIdle()

        // submittedId should be the same character id
        assertEquals(id, viewModel.uiState.value.submittedId)
        assertTrue(viewModel.uiState.value.validationErrors.isEmpty())
    }

    @Test
    fun `field changes update state correctly`() {
        val viewModel = buildViewModel()
        viewModel.onNameChange("Gimli")
        viewModel.onSpeciesChange("Dwarf")
        viewModel.onClassChange(ClassOption.FIGHTER)
        viewModel.onLevelChange("7")
        viewModel.onAbilityScoreChange(Ability.STRENGTH, "18")
        viewModel.onArmourClassOverrideChange("15")

        val state = viewModel.uiState.value
        assertEquals("Gimli", state.name)
        assertEquals("Dwarf", state.species)
        assertEquals(ClassOption.FIGHTER, state.characterClass)
        assertEquals("7", state.level)
        assertEquals("18", state.abilityScores[Ability.STRENGTH])
        assertEquals("15", state.armourClassOverride)
    }

    @Test
    fun `edit mode pre-fills the form with the existing character`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(
                CharacterInput(
                    name = "Legolas",
                    species = "Elf",
                    characterClass = ClassOption.RANGER,
                    level = 6,
                    abilityScores = CharacterInput.AbilityScoreInput(11, 18, 12, 13, 15, 9)
                )
            )
        ).id
        editCharacter.execute(
            EditCharacter.Input(
                id = id,
                character = CharacterInput(
                    name = "Legolas",
                    species = "Elf",
                    characterClass = ClassOption.RANGER,
                    level = 6,
                    abilityScores = CharacterInput.AbilityScoreInput(11, 18, 12, 13, 15, 9),
                    armourClassOverride = 17
                ),
            )
        )

        val viewModel = buildViewModel(editId = id)
        assertTrue(viewModel.uiState.value.isLoading)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Legolas", state.name)
        assertEquals("Elf", state.species)
        assertEquals(ClassOption.RANGER, state.characterClass)
        assertEquals("6", state.level)
        assertEquals("11", state.abilityScores[Ability.STRENGTH])
        assertEquals("18", state.abilityScores[Ability.DEXTERITY])
        assertEquals("12", state.abilityScores[Ability.CONSTITUTION])
        assertEquals("13", state.abilityScores[Ability.INTELLIGENCE])
        assertEquals("15", state.abilityScores[Ability.WISDOM])
        assertEquals("9", state.abilityScores[Ability.CHARISMA])
        assertEquals("17", state.armourClassOverride)
        assertTrue(state.overrideArmourClass)
        assertEquals(46, state.preview?.hitpoints)
    }

    @Test
    fun `edit mode with unknown character reports an error`() = runTest {
        val id = Uuid.random()

        val viewModel = buildViewModel(editId = id)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(listOf("No character with id: $id"), state.validationErrors)
    }

    @Test
    fun `submit is ignored while the character is still loading`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(
                CharacterInput(
                    "Gandalf",
                    "Maia",
                    ClassOption.WIZARD,
                    20,
                    CharacterInput.AbilityScoreInput(10, 12, 14, 20, 18, 16)
                )
            )
        ).id

        val viewModel = buildViewModel(editId = id)
        viewModel.submit()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.submittedId)
        assertEquals("Gandalf", assertNotNull(store.get(id)).details.name.value)
    }

    @Test
    fun `stepping the level moves it by one`() = runTest {
        val viewModel = buildViewModel()
        viewModel.fillValidForm(level = "4")

        viewModel.incrementLevel()
        assertEquals("5", viewModel.uiState.value.level)
        viewModel.decrementLevel()
        viewModel.decrementLevel()
        assertEquals("3", viewModel.uiState.value.level)
        advanceUntilIdle()
        assertEquals(21, viewModel.uiState.value.preview?.hitpoints)
    }

    @Test
    fun `stepping the level stays between 1 and 20`() {
        val viewModel = buildViewModel()
        viewModel.onLevelChange("1")
        assertFalse(viewModel.uiState.value.canDecrementLevel)
        viewModel.decrementLevel()
        assertEquals("1", viewModel.uiState.value.level)

        viewModel.onLevelChange("20")
        assertFalse(viewModel.uiState.value.canIncrementLevel)
        viewModel.incrementLevel()
        assertEquals("20", viewModel.uiState.value.level)
        assertTrue(viewModel.uiState.value.canDecrementLevel)
    }

    @Test
    fun `stepping an out-of-range level brings it back into range`() {
        val viewModel = buildViewModel()
        viewModel.onLevelChange("25")
        viewModel.decrementLevel()
        assertEquals("20", viewModel.uiState.value.level)

        viewModel.onLevelChange("-3")
        viewModel.incrementLevel()
        assertEquals("1", viewModel.uiState.value.level)
    }

    @Test
    fun `stepping a blank or non-numeric level resets it to 1`() {
        val viewModel = buildViewModel()
        viewModel.onLevelChange("")
        viewModel.incrementLevel()
        assertEquals("1", viewModel.uiState.value.level)

        viewModel.onLevelChange("abc")
        viewModel.decrementLevel()
        assertEquals("1", viewModel.uiState.value.level)
    }

    @Test
    fun `speed defaults to 30 and is saved`() = runTest {
        val viewModel = buildViewModel()
        assertEquals("30", viewModel.uiState.value.speed)
        viewModel.fillValidForm()
        viewModel.onSpeedChange("25")
        viewModel.submit()
        advanceUntilIdle()

        val id = assertNotNull(viewModel.uiState.value.submittedId)
        assertEquals(25, assertNotNull(store.get(id)).details.speed.value)
    }

    @Test
    fun `edit mode pre-fills the speed`() = runTest {
        val id = createCharacter.execute(
            CreateCharacter.Input(
                CharacterInput("Pip", "Halfling", ClassOption.ROGUE, 4, CharacterInput.AbilityScoreInput(8, 16, 12, 13, 10, 14), speed = 25)
            )
        ).id

        val viewModel = buildViewModel(editId = id)
        advanceUntilIdle()

        assertEquals("25", viewModel.uiState.value.speed)
    }

    @Test
    fun `an invalid speed is reported`() = runTest {
        val viewModel = buildViewModel()
        viewModel.fillValidForm()
        viewModel.onSpeedChange("33")
        viewModel.submit()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.submittedId)
        assertEquals(listOf("Speed must be a multiple of 5 between 0 and 120"), viewModel.uiState.value.validationErrors)
    }

    @Test
    fun `create mode does not load anything`() {
        val state = buildViewModel().uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isEditing)
    }

    @Test
    fun `edit mode is flagged so the form can say it is editing`() = runTest {
        val viewModel = buildViewModel(editId = Uuid.random())
        assertTrue(viewModel.uiState.value.isEditing)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isEditing)
    }
}
