package com.dndstats.android.ui.characterlist

import com.dndstats.android.ui.IoDispatcherGuard
import com.dndstats.android.ui.id
import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.character.DeleteCharacter
import com.dndstats.usecases.character.ListCharacters
import com.dndstats.usecases.play.AddCondition
import com.dndstats.usecases.play.StartConcentrating
import com.dndstats.usecases.play.TakeDamage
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CharacterListViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val io = IoDispatcherGuard(testDispatcher)
    private lateinit var store: InMemoryCharacterStore
    private lateinit var listCharacters: ListCharacters
    private lateinit var deleteCharacter: DeleteCharacter
    private lateinit var createCharacter: CreateCharacter

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        store = InMemoryCharacterStore()
        listCharacters = ListCharacters(io.guard(store))
        deleteCharacter = DeleteCharacter(io.guard(store))
        createCharacter = CreateCharacter(store)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        assertEquals(emptyList(), io.violations)
    }

    private fun defaultScores() = CharacterInput.AbilityScoreInput(15, 13, 14, 10, 12, 8)

    private fun createTestCharacter(name: String = "Aragorn") =
        createCharacter.execute(
            CreateCharacter.Input(
                CharacterInput(
                    name = name,
                    species = "Human",
                    characterClass = ClassOption.FIGHTER,
                    level = 5,
                    abilityScores = defaultScores()
                )
            )
        )

    @Test
    fun `initial state shows empty list after loading`() = runTest {
        val viewModel = CharacterListViewModel(listCharacters, deleteCharacter, io.dispatcher)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.characters.isEmpty())
        assertEquals(false, state.isLoading)
    }

    @Test
    fun `loadCharacters populates list from store`() = runTest {
        createTestCharacter("Gandalf")
        createTestCharacter("Frodo")

        val viewModel = CharacterListViewModel(listCharacters, deleteCharacter, io.dispatcher)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.characters.size)
        assertTrue(state.characters.any { it.name == "Gandalf" })
        assertTrue(state.characters.any { it.name == "Frodo" })
    }

    @Test
    fun `list rows carry species, armour class and hit points`() = runTest {
        createTestCharacter("Gandalf")

        val viewModel = CharacterListViewModel(listCharacters, deleteCharacter, io.dispatcher)
        advanceUntilIdle()

        val character = viewModel.uiState.value.characters.single()
        assertEquals("Human", character.species)
        assertEquals(11, character.armourClass)
        assertEquals(44, character.hitpoints)
    }

    @Test
    fun `list rows carry current hit points after damage`() = runTest {
        val id = createTestCharacter("Gandalf").id
        TakeDamage(store).execute(TakeDamage.Input(id, 10))

        val viewModel = CharacterListViewModel(listCharacters, deleteCharacter, io.dispatcher)
        advanceUntilIdle()

        val character = viewModel.uiState.value.characters.single()
        assertEquals(34, character.currentHitpoints)
        assertEquals(44, character.hitpoints)
    }

    @Test
    fun `list rows carry active conditions`() = runTest {
        val id = createTestCharacter("Gandalf").id
        AddCondition(store).execute(AddCondition.Input(id, "Poisoned"))
        StartConcentrating(store).execute(StartConcentrating.Input(id, "Bless"))

        val viewModel = CharacterListViewModel(listCharacters, deleteCharacter, io.dispatcher)
        advanceUntilIdle()

        assertEquals(listOf("Poisoned", "Concentrating: Bless"), viewModel.uiState.value.characters.single().conditions)
    }

    @Test
    fun `requestDelete sets pendingDeleteId`() = runTest {
        val output = createTestCharacter()
        val id = output.id

        val viewModel = CharacterListViewModel(listCharacters, deleteCharacter, io.dispatcher)
        advanceUntilIdle()

        viewModel.requestDelete(id)

        assertEquals(id, viewModel.uiState.value.pendingDeleteId)
    }

    @Test
    fun `cancelDelete clears pendingDeleteId`() = runTest {
        val output = createTestCharacter()
        val viewModel = CharacterListViewModel(listCharacters, deleteCharacter, io.dispatcher)
        advanceUntilIdle()

        viewModel.requestDelete(output.id)
        viewModel.cancelDelete()

        assertNull(viewModel.uiState.value.pendingDeleteId)
    }

    @Test
    fun `confirmDelete removes character and refreshes list`() = runTest {
        val output = createTestCharacter("Legolas")
        val id = output.id

        val viewModel = CharacterListViewModel(listCharacters, deleteCharacter, io.dispatcher)
        advanceUntilIdle()

        viewModel.requestDelete(id)
        viewModel.confirmDelete()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.characters.isEmpty())
        assertNull(state.pendingDeleteId)
    }
}
