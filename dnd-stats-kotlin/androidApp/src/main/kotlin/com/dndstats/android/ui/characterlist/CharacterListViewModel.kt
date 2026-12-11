package com.dndstats.android.ui.characterlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.usecases.character.DeleteCharacter
import com.dndstats.usecases.character.ListCharacters
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.uuid.Uuid

data class CharacterListUiState(
    val characters: List<ListCharacters.CharacterSummary> = emptyList(),
    val isLoading: Boolean = false,
    val pendingDeleteId: Uuid? = null,
)

class CharacterListViewModel(
    private val listCharacters: ListCharacters,
    private val deleteCharacter: DeleteCharacter,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CharacterListUiState(isLoading = true))
    val uiState: StateFlow<CharacterListUiState> = _uiState.asStateFlow()

    init {
        loadCharacters()
    }

    fun loadCharacters() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val output = withContext(ioDispatcher) { listCharacters.execute() }
            _uiState.update { it.copy(characters = output.characters, isLoading = false) }
        }
    }

    fun requestDelete(id: Uuid) {
        _uiState.update { it.copy(pendingDeleteId = id) }
    }

    fun cancelDelete() {
        _uiState.update { it.copy(pendingDeleteId = null) }
    }

    fun confirmDelete() {
        val id = _uiState.value.pendingDeleteId ?: return
        viewModelScope.launch {
            runCatching { withContext(ioDispatcher) { deleteCharacter.execute(DeleteCharacter.Input(id)) } }
            _uiState.update { it.copy(pendingDeleteId = null) }
            loadCharacters()
        }
    }

    class Factory(
        private val listCharacters: ListCharacters,
        private val deleteCharacter: DeleteCharacter,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CharacterListViewModel(listCharacters, deleteCharacter) as T
    }
}
