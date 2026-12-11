package com.dndstats.android.ui.charactersheet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.android.ui.UNEXPECTED_ERROR
import com.dndstats.android.ui.WEAPON_NOT_FOUND
import com.dndstats.android.ui.characterNotFound
import com.dndstats.usecases.DeleteWeapon
import com.dndstats.usecases.EquipWeapon
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.GetLog
import com.dndstats.usecases.LogEvent
import com.dndstats.usecases.UndoLastEntry
import com.dndstats.usecases.UnequipWeapon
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
        val conditions: ConditionsUiState = ConditionsUiState(),
        val selectedTab: SheetTab = SheetTab.ACTIONS,
        val log: GetLog.Output.Found = GetLog.Output.Found(emptyList(), null),
        val undone: LogEvent? = null,
        val message: String? = null,
    ) : CharacterSheetUiState {
        val actionSections: List<ActionSection> get() = sheet.actionSections()
        val tabs: List<SheetTab> get() = SheetTab.entries.filter { it != SheetTab.SPELLS || sheet.spellcasting != null }
        val visibleTab: SheetTab get() = selectedTab.takeIf { it in tabs } ?: SheetTab.ACTIONS
    }
    data class Error(val message: String) : CharacterSheetUiState
}

class CharacterSheetViewModel(
    private val useCases: SheetUseCases,
    private val characterId: Uuid,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow<CharacterSheetUiState>(CharacterSheetUiState.Loading)
    val uiState: StateFlow<CharacterSheetUiState> = _uiState.asStateFlow()

    val conditions: ConditionActions = ConditionsController(
        useCases = useCases.conditions,
        characterId = characterId,
        scope = viewModelScope,
        ioDispatcher = ioDispatcher,
        updateState = { transform -> updateSuccess { it.copy(conditions = transform(it.conditions)) } },
        sheet = SheetCallbacks(reload = ::loadSheet, undoLast = ::undoLast),
    )

    val combat: CombatActions = CombatController(useCases.combat, characterId, ::runThenReload)

    val items: ItemCommands = ItemsController(useCases.gear, characterId, ::runThenReload)

    val resources: ResourceCommands = ResourcesController(useCases.resources, characterId, ::runThenReload)

    init {
        loadSheet()
    }

    fun loadSheet() {
        viewModelScope.launch {
            if (_uiState.value !is CharacterSheetUiState.Success) {
                _uiState.update { CharacterSheetUiState.Loading }
            }
            val output = runCatching {
                withContext(ioDispatcher) { useCases.getCharacterSheet.execute(GetCharacterSheet.Input(characterId)) }
            }.getOrNull()
            val log = runCatching {
                withContext(ioDispatcher) { useCases.log.getLog.execute(GetLog.Input(characterId)) as? GetLog.Output.Found }
            }.getOrNull()
            _uiState.update { state ->
                when (output) {
                    is GetCharacterSheet.Output.Found -> {
                        val success = (state as? CharacterSheetUiState.Success)?.copy(sheet = output.sheet)
                            ?: CharacterSheetUiState.Success(output.sheet)
                        log?.let { success.copy(log = it) } ?: success
                    }
                    GetCharacterSheet.Output.NotFound -> CharacterSheetUiState.Error(characterNotFound(characterId))
                    null -> CharacterSheetUiState.Error(UNEXPECTED_ERROR)
                }
            }
        }
    }

    fun selectTab(tab: SheetTab) = updateSuccess { it.copy(selectedTab = tab) }

    fun undoLast() {
        viewModelScope.launch {
            val output = runCatching {
                withContext(ioDispatcher) { useCases.log.undoLastEntry.execute(UndoLastEntry.Input(characterId)) }
            }.getOrNull()
            if (output is UndoLastEntry.Output.Undone) updateSuccess { it.copy(undone = output.event) }
            loadSheet()
        }
    }

    fun clearUndone() = updateSuccess { it.copy(undone = null) }

    fun clearMessage() = updateSuccess { it.copy(message = null) }

    fun requestDeleteWeapon(weaponId: Uuid) = updateSuccess { state ->
        state.copy(pendingDeleteWeapon = state.sheet.weapons.firstOrNull { it.id == weaponId })
    }

    fun cancelDeleteWeapon() = updateSuccess { it.copy(pendingDeleteWeapon = null) }

    fun confirmDeleteWeapon() {
        val weapon = (_uiState.value as? CharacterSheetUiState.Success)?.pendingDeleteWeapon ?: return
        updateSuccess { it.copy(pendingDeleteWeapon = null) }
        runThenReload {
            when (useCases.gear.deleteWeapon.execute(DeleteWeapon.Input(characterId, weapon.id))) {
                DeleteWeapon.Output.Deleted -> null
                DeleteWeapon.Output.CharacterNotFound -> characterNotFound(characterId)
                DeleteWeapon.Output.WeaponNotFound -> WEAPON_NOT_FOUND
            }
        }
    }

    fun equip(weaponId: Uuid) = runThenReload {
        when (useCases.gear.equipWeapon.execute(EquipWeapon.Input(characterId, weaponId))) {
            EquipWeapon.Output.Equipped -> null
            EquipWeapon.Output.CharacterNotFound -> characterNotFound(characterId)
            EquipWeapon.Output.WeaponNotFound -> WEAPON_NOT_FOUND
        }
    }

    fun unequip() = runThenReload {
        when (useCases.gear.unequipWeapon.execute(UnequipWeapon.Input(characterId))) {
            UnequipWeapon.Output.Unequipped -> null
            UnequipWeapon.Output.CharacterNotFound -> characterNotFound(characterId)
        }
    }

    private fun runThenReload(action: () -> String?) {
        viewModelScope.launch {
            val error = runCatching { withContext(ioDispatcher) { action() } }.getOrElse { UNEXPECTED_ERROR }
            if (error != null) updateSuccess { it.copy(message = error) }
            loadSheet()
        }
    }

    private fun updateSuccess(transform: (CharacterSheetUiState.Success) -> CharacterSheetUiState.Success) =
        _uiState.update { state -> if (state is CharacterSheetUiState.Success) transform(state) else state }

    class Factory(private val useCases: SheetUseCases, private val characterId: Uuid) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CharacterSheetViewModel(useCases, characterId) as T
    }
}
