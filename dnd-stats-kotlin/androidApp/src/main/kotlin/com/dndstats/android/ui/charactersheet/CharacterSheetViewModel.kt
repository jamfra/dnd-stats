package com.dndstats.android.ui.charactersheet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.android.ui.FEATURE_NOT_FOUND
import com.dndstats.android.ui.SLOT_NOT_FOUND
import com.dndstats.android.ui.UNEXPECTED_ERROR
import com.dndstats.android.ui.WEAPON_NOT_FOUND
import com.dndstats.android.ui.characterNotFound
import com.dndstats.usecases.DeleteWeapon
import com.dndstats.usecases.EquipWeapon
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.RestoreFeatureUse
import com.dndstats.usecases.RestoreSpellSlot
import com.dndstats.usecases.SpendSpellSlot
import com.dndstats.usecases.UnequipWeapon
import com.dndstats.usecases.UseFeature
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
        reload = ::loadSheet,
    )

    val combat: CombatActions = CombatController(useCases.combat, characterId, ::runThenReload)

    val items: ItemCommands = ItemsController(useCases.gear, characterId, ::runThenReload)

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
                ) { useCases.getCharacterSheet.execute(GetCharacterSheet.Input(characterId)) }
            }.getOrNull()
            _uiState.update { state ->
                when (output) {
                    is GetCharacterSheet.Output.Found ->
                        (state as? CharacterSheetUiState.Success)?.copy(sheet = output.sheet) ?: CharacterSheetUiState.Success(output.sheet)
                    GetCharacterSheet.Output.NotFound -> CharacterSheetUiState.Error(characterNotFound(characterId))
                    null -> CharacterSheetUiState.Error(UNEXPECTED_ERROR)
                }
            }
        }
    }

    fun selectTab(tab: SheetTab) = updateSuccess { it.copy(selectedTab = tab) }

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

    fun useFeature(featureId: Uuid) = runThenReload {
        when (useCases.features.useFeature.execute(UseFeature.Input(characterId, featureId))) {
            UseFeature.Output.Used, UseFeature.Output.NoUsesLeft, UseFeature.Output.SlotSpent -> null
            UseFeature.Output.NotFound -> FEATURE_NOT_FOUND
        }
    }

    fun restoreFeatureUse(featureId: Uuid) = runThenReload {
        when (useCases.features.restoreFeatureUse.execute(RestoreFeatureUse.Input(characterId, featureId))) {
            RestoreFeatureUse.Output.Restored -> null
            RestoreFeatureUse.Output.NotFound -> FEATURE_NOT_FOUND
        }
    }

    fun spendSlot(level: Int) = runThenReload {
        when (useCases.spells.spendSpellSlot.execute(SpendSpellSlot.Input(characterId, level))) {
            SpendSpellSlot.Output.Spent, SpendSpellSlot.Output.NoSlotsLeft -> null
            SpendSpellSlot.Output.NoSuchSlotLevel -> SLOT_NOT_FOUND
            SpendSpellSlot.Output.NotFound -> characterNotFound(characterId)
        }
    }

    fun restoreSlot(level: Int) = runThenReload {
        when (useCases.spells.restoreSpellSlot.execute(RestoreSpellSlot.Input(characterId, level))) {
            RestoreSpellSlot.Output.Restored -> null
            RestoreSpellSlot.Output.NoSuchSlotLevel -> SLOT_NOT_FOUND
            RestoreSpellSlot.Output.NotFound -> characterNotFound(characterId)
        }
    }

    private fun runThenReload(action: () -> String?) {
        viewModelScope.launch {
            val error = runCatching { withContext(ioDispatcher) { action() } }.getOrElse { UNEXPECTED_ERROR }
            if (error == null) loadSheet() else _uiState.update { CharacterSheetUiState.Error(error) }
        }
    }

    private fun updateSuccess(transform: (CharacterSheetUiState.Success) -> CharacterSheetUiState.Success) =
        _uiState.update { state -> if (state is CharacterSheetUiState.Success) transform(state) else state }

    class Factory(private val useCases: SheetUseCases, private val characterId: Uuid) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CharacterSheetViewModel(useCases, characterId) as T
    }
}
