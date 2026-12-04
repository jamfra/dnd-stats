package com.dndstats.android.ui.charactersheet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.android.ui.UNEXPECTED_ERROR
import com.dndstats.android.ui.WEAPON_NOT_FOUND
import com.dndstats.android.ui.characterNotFound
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
        val sheet: GetCharacterSheet.CharacterSheet,
        val pendingDeleteWeapon: GetCharacterSheet.WeaponSummary? = null,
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
            val output = runCatching {
                withContext(
                    ioDispatcher
                ) { getCharacterSheet.execute(GetCharacterSheet.Input(Uuid.parse(characterId))) }
            }.getOrNull()
            _uiState.update {
                when (output) {
                    is GetCharacterSheet.Output.Found -> CharacterSheetUiState.Success(output.sheet)
                    GetCharacterSheet.Output.NotFound -> CharacterSheetUiState.Error(characterNotFound(characterId))
                    null -> CharacterSheetUiState.Error(UNEXPECTED_ERROR)
                }
            }
        }
    }

    fun requestDeleteWeapon(weaponId: String) = updateSuccess { state ->
        state.copy(pendingDeleteWeapon = state.sheet.weapons.firstOrNull { it.id == weaponId })
    }

    fun cancelDeleteWeapon() = updateSuccess { it.copy(pendingDeleteWeapon = null) }

    fun confirmDeleteWeapon() {
        val weapon = (_uiState.value as? CharacterSheetUiState.Success)?.pendingDeleteWeapon ?: return
        viewModelScope.launch {
            val output = runCatching {
                withContext(
                    ioDispatcher
                ) { deleteWeapon.execute(DeleteWeapon.Input(Uuid.parse(characterId), Uuid.parse(weapon.id))) }
            }.getOrNull()
            val error = when (output) {
                DeleteWeapon.Output.Deleted -> null
                DeleteWeapon.Output.CharacterNotFound -> characterNotFound(characterId)
                DeleteWeapon.Output.WeaponNotFound -> WEAPON_NOT_FOUND
                null -> UNEXPECTED_ERROR
            }
            if (error == null) loadSheet() else _uiState.update { CharacterSheetUiState.Error(error) }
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
