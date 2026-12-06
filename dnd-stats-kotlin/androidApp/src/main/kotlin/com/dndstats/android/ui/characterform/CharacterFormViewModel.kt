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

data class CharacterFormUiState(
    val name: String = "",
    val species: String = "",
    val characterClass: String = "",
    val level: String = "1",
    val strength: String = "15",
    val dexterity: String = "13",
    val constitution: String = "14",
    val intelligence: String = "10",
    val wisdom: String = "12",
    val charisma: String = "8",
    val armourClassOverride: String = "",
    val overrideArmourClass: Boolean = false,
    val preview: PreviewCharacter.Output? = null,
    val validationErrors: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val submittedId: Uuid? = null,
)

class CharacterFormViewModel(
    private val createCharacter: CreateCharacter,
    private val editCharacter: EditCharacter,
    getCharacterSheet: GetCharacterSheet,
    private val previewCharacter: PreviewCharacter,
    private val editId: Uuid?,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CharacterFormUiState(isLoading = editId != null))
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

    fun onNameChange(value: String) = edit { it.copy(name = value) }
    fun onSpeciesChange(value: String) = edit { it.copy(species = value) }
    fun onClassChange(value: String) = edit { it.copy(characterClass = value) }
    fun onLevelChange(value: String) = edit { it.copy(level = value) }
    fun onStrengthChange(value: String) = edit { it.copy(strength = value) }
    fun onDexterityChange(value: String) = edit { it.copy(dexterity = value) }
    fun onConstitutionChange(value: String) = edit { it.copy(constitution = value) }
    fun onIntelligenceChange(value: String) = edit { it.copy(intelligence = value) }
    fun onWisdomChange(value: String) = edit { it.copy(wisdom = value) }
    fun onCharismaChange(value: String) = edit { it.copy(charisma = value) }
    fun onArmourClassOverrideChange(value: String) = edit {
        it.copy(armourClassOverride = value, overrideArmourClass = true)
    }
    fun onOverrideArmourClassChange(enabled: Boolean) = edit {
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

    fun submit() {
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

private fun CharacterFormUiState.populatedFrom(sheet: GetCharacterSheet.CharacterSheet): CharacterFormUiState {
    fun score(name: String) = sheet.abilityScores.getValue(name).score.toString()
    return copy(
        name = sheet.name,
        species = sheet.species,
        characterClass = sheet.characterClass,
        level = sheet.level.toString(),
        strength = score("strength"),
        dexterity = score("dexterity"),
        constitution = score("constitution"),
        intelligence = score("intelligence"),
        wisdom = score("wisdom"),
        charisma = score("charisma"),
        armourClassOverride = sheet.armourClassOverride?.toString() ?: "",
        overrideArmourClass = sheet.armourClassOverride != null,
        isLoading = false,
    )
}

private fun CharacterFormUiState.toCharacterInput(): CharacterInput {
    fun int(value: String) = value.toIntOrNull() ?: 0
    return CharacterInput(
        name = name,
        species = species,
        characterClass = characterClass,
        level = int(level),
        abilityScores = CharacterInput.AbilityScoreInput(
            strength = int(strength),
            dexterity = int(dexterity),
            constitution = int(constitution),
            intelligence = int(intelligence),
            wisdom = int(wisdom),
            charisma = int(charisma),
        ),
        armourClassOverride = if (armourClassOverride.isBlank()) null else armourClassOverride.toIntOrNull() ?: -1,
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
