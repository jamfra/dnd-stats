package com.dndstats.android.ui.charactersheet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.usecases.DeleteWeapon
import com.dndstats.usecases.GetCharacterSheet
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.uuid.Uuid

sealed interface CharacterSheetUiState {
    data object Loading : CharacterSheetUiState
    data class Success(
        val sheet: GetCharacterSheet.SheetDto,
        val pendingDeleteWeapon: GetCharacterSheet.WeaponDto? = null,
    ) : CharacterSheetUiState
    data class Error(val message: String) : CharacterSheetUiState
}

class CharacterSheetViewModel(
    private val getCharacterSheet: GetCharacterSheet,
    private val deleteWeapon: DeleteWeapon,
    private val characterId: String,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow<CharacterSheetUiState>(CharacterSheetUiState.Loading)
    val uiState: StateFlow<CharacterSheetUiState> = _uiState.asStateFlow()

    init {
        loadSheet()
    }

    fun loadSheet() {
        viewModelScope.launch {
            if (_uiState.value !is CharacterSheetUiState.Success) {
                _uiState.update { CharacterSheetUiState.Loading }
            }
            runCatching {
                withContext(
                    ioDispatcher
                ) { getCharacterSheet.execute(GetCharacterSheet.Input(Uuid.parse(characterId))) }
            }.fold(
                onSuccess = { output -> _uiState.update { CharacterSheetUiState.Success(output.sheet) } },
                onFailure = { e -> _uiState.update { CharacterSheetUiState.Error(e.message ?: "Unknown error") } },
            )
        }
    }

    fun requestDeleteWeapon(weaponId: String) = updateSuccess { state ->
        state.copy(pendingDeleteWeapon = state.sheet.weapons.firstOrNull { it.id == weaponId })
    }

    fun cancelDeleteWeapon() = updateSuccess { it.copy(pendingDeleteWeapon = null) }

    fun confirmDeleteWeapon() {
        val weapon = (_uiState.value as? CharacterSheetUiState.Success)?.pendingDeleteWeapon ?: return
        viewModelScope.launch {
            runCatching {
                withContext(
                    ioDispatcher
                ) { deleteWeapon.execute(DeleteWeapon.Input(Uuid.parse(characterId), Uuid.parse(weapon.id))) }
            }.onFailure { e ->
                _uiState.update { CharacterSheetUiState.Error(e.message ?: "Unknown error") }
                return@launch
            }
            loadSheet()
        }
    }

    private fun updateSuccess(transform: (CharacterSheetUiState.Success) -> CharacterSheetUiState.Success) =
        _uiState.update { state -> if (state is CharacterSheetUiState.Success) transform(state) else state }

    class Factory(
        private val getCharacterSheet: GetCharacterSheet,
        private val deleteWeapon: DeleteWeapon,
        private val characterId: String,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CharacterSheetViewModel(getCharacterSheet, deleteWeapon, characterId) as T
    }
}
