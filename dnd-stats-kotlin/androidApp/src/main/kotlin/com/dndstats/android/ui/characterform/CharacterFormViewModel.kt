package com.dndstats.android.ui.characterform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.android.ui.UNEXPECTED_ERROR
import com.dndstats.android.ui.characterNotFound
import com.dndstats.android.ui.message
import com.dndstats.usecases.CharacterInput
import com.dndstats.usecases.CreateCharacter
import com.dndstats.usecases.EditCharacter
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.PreviewCharacter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.uuid.Uuid

enum class Ability(val key: String) {
    STRENGTH("strength"),
    DEXTERITY("dexterity"),
    CONSTITUTION("constitution"),
    INTELLIGENCE("intelligence"),
    WISDOM("wisdom"),
    CHARISMA("charisma"),
}

private const val MIN_LEVEL = 1
private const val MAX_LEVEL = 20

private val DEFAULT_ABILITY_SCORES = mapOf(
    Ability.STRENGTH to "15",
    Ability.DEXTERITY to "13",
    Ability.CONSTITUTION to "14",
    Ability.INTELLIGENCE to "10",
    Ability.WISDOM to "12",
    Ability.CHARISMA to "8",
)

data class CharacterFormUiState(
    val name: String = "",
    val species: String = "",
    val characterClass: String = "",
    val level: String = "1",
    val abilityScores: Map<Ability, String> = DEFAULT_ABILITY_SCORES,
    val armourClassOverride: String = "",
    val speed: String = CharacterInput.DEFAULT_SPEED.toString(),
    val overrideArmourClass: Boolean = false,
    val preview: PreviewCharacter.Output? = null,
    val validationErrors: List<String> = emptyList(),
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val submittedId: Uuid? = null,
) {
    val canDecrementLevel: Boolean get() = level.toIntOrNull()?.let { it > MIN_LEVEL } ?: true
    val canIncrementLevel: Boolean get() = level.toIntOrNull()?.let { it < MAX_LEVEL } ?: true
}

class CharacterFormViewModel(
    private val createCharacter: CreateCharacter,
    private val editCharacter: EditCharacter,
    getCharacterSheet: GetCharacterSheet,
    private val previewCharacter: PreviewCharacter,
    private val editId: Uuid?,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel(), CharacterFormActions {

    private val _uiState = MutableStateFlow(
        CharacterFormUiState(isEditing = editId != null, isLoading = editId != null)
    )
    val uiState: StateFlow<CharacterFormUiState> = _uiState.asStateFlow()
    private var previewJob: Job? = null

    init {
        if (editId == null) {
            edit { it }
        } else {
            viewModelScope.launch {
                val output = runCatching {
                    withContext(ioDispatcher) { getCharacterSheet.execute(GetCharacterSheet.Input(editId)) }
                }.getOrNull()
                _uiState.update {
                    when (output) {
                        is GetCharacterSheet.Output.Found -> it.populatedFrom(output.sheet)
                        GetCharacterSheet.Output.NotFound -> it.copy(
                            isLoading = false,
                            validationErrors = listOf(characterNotFound(editId))
                        )
                        null -> it.copy(isLoading = false, validationErrors = listOf(UNEXPECTED_ERROR))
                    }
                }
                edit { it }
            }
        }
    }

    // ── Field updates ────────────────────────────────────────────────────────

    override fun onNameChange(value: String) = edit { it.copy(name = value) }
    override fun onSpeciesChange(value: String) = edit { it.copy(species = value) }
    override fun onClassChange(value: String) = edit { it.copy(characterClass = value) }
    override fun onLevelChange(value: String) = edit { it.copy(level = value) }
    override fun onSpeedChange(value: String) = edit { it.copy(speed = value) }
    override fun incrementLevel() = edit { it.copy(level = it.steppedLevel(1)) }
    override fun decrementLevel() = edit { it.copy(level = it.steppedLevel(-1)) }
    override fun onAbilityScoreChange(ability: Ability, value: String) = edit {
        it.copy(abilityScores = it.abilityScores + (ability to value))
    }
    override fun onArmourClassOverrideChange(value: String) = edit {
        it.copy(armourClassOverride = value, overrideArmourClass = true)
    }
    override fun onOverrideArmourClassChange(enabled: Boolean) = edit {
        it.copy(overrideArmourClass = enabled, armourClassOverride = if (enabled) it.armourClassOverride else "")
    }

    private fun edit(transform: (CharacterFormUiState) -> CharacterFormUiState) {
        _uiState.update(transform)
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            val input = PreviewCharacter.Input(_uiState.value.toCharacterInput())
            val output = runCatching { withContext(ioDispatcher) { previewCharacter.execute(input) } }.getOrNull()
            _uiState.update { it.copy(preview = output) }
        }
    }

    // ── Submit ───────────────────────────────────────────────────────────────

    override fun submit() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, validationErrors = emptyList()) }
            val input = _uiState.value.toCharacterInput()
            val result = runCatching {
                withContext(
                    ioDispatcher
                ) { saveCharacter(createCharacter, editCharacter, editId, input) }
            }.getOrElse { SaveResult.Failed(listOf(UNEXPECTED_ERROR)) }
            _uiState.update {
                when (result) {
                    is SaveResult.Saved -> it.copy(isSubmitting = false, submittedId = result.id)
                    is SaveResult.Failed -> it.copy(isSubmitting = false, validationErrors = result.errors)
                }
            }
        }
    }

    class Factory(
        private val createCharacter: CreateCharacter,
        private val editCharacter: EditCharacter,
        private val getCharacterSheet: GetCharacterSheet,
        private val previewCharacter: PreviewCharacter,
        private val editId: Uuid?,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CharacterFormViewModel(createCharacter, editCharacter, getCharacterSheet, previewCharacter, editId) as T
    }
}

private fun CharacterFormUiState.steppedLevel(delta: Int): String {
    val current = level.toIntOrNull() ?: return MIN_LEVEL.toString()
    return (current + delta).coerceIn(MIN_LEVEL, MAX_LEVEL).toString()
}

private fun CharacterFormUiState.populatedFrom(sheet: GetCharacterSheet.CharacterSheet): CharacterFormUiState {
    return copy(
        name = sheet.name,
        species = sheet.species,
        characterClass = sheet.characterClass,
        level = sheet.level.toString(),
        abilityScores = Ability.entries.associateWith { sheet.abilityScores.getValue(it.key).score.toString() },
        armourClassOverride = sheet.armourClassOverride?.toString() ?: "",
        overrideArmourClass = sheet.armourClassOverride != null,
        speed = sheet.speed.toString(),
        isLoading = false,
    )
}

private fun CharacterFormUiState.toCharacterInput(): CharacterInput {
    fun int(value: String) = value.toIntOrNull() ?: 0
    fun score(ability: Ability) = int(abilityScores[ability].orEmpty())
    return CharacterInput(
        name = name,
        species = species,
        characterClass = characterClass,
        level = int(level),
        abilityScores = CharacterInput.AbilityScoreInput(
            strength = score(Ability.STRENGTH),
            dexterity = score(Ability.DEXTERITY),
            constitution = score(Ability.CONSTITUTION),
            intelligence = score(Ability.INTELLIGENCE),
            wisdom = score(Ability.WISDOM),
            charisma = score(Ability.CHARISMA),
        ),
        armourClassOverride = if (armourClassOverride.isBlank()) null else armourClassOverride.toIntOrNull() ?: -1,
        speed = speed.trim().toIntOrNull() ?: -1,
    )
}

private sealed interface SaveResult {
    data class Saved(val id: Uuid) : SaveResult

    data class Failed(val errors: List<String>) : SaveResult
}

private fun saveCharacter(
    createCharacter: CreateCharacter,
    editCharacter: EditCharacter,
    editId: Uuid?,
    input: CharacterInput,
): SaveResult =
    if (editId == null) {
        when (val output = createCharacter.execute(CreateCharacter.Input(input))) {
            is CreateCharacter.Output.Created -> SaveResult.Saved(output.id)
            is CreateCharacter.Output.Invalid -> SaveResult.Failed(output.errors.map { it.message() })
        }
    } else {
        when (val output = editCharacter.execute(EditCharacter.Input(editId, input))) {
            EditCharacter.Output.Edited -> SaveResult.Saved(editId)
            is EditCharacter.Output.Invalid -> SaveResult.Failed(output.errors.map { it.message() })
            EditCharacter.Output.NotFound -> SaveResult.Failed(listOf(characterNotFound(editId)))
        }
    }
