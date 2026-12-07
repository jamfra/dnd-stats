package com.dndstats.android.ui.weaponform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.android.ui.UNEXPECTED_ERROR
import com.dndstats.android.ui.WEAPON_NOT_FOUND
import com.dndstats.android.ui.characterNotFound
import com.dndstats.android.ui.message
import com.dndstats.usecases.AddWeapon
import com.dndstats.usecases.EditWeapon
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.PreviewAttack
import com.dndstats.usecases.WeaponInput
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

data class WeaponFormUiState(
    val name: String = "",
    val diceCount: String = "1",
    val dieSize: Int = 8,
    val damageType: String = "",
    val ability: String = "Strength",
    val magicBonus: String = "0",
    val proficient: Boolean = true,
    val isEdit: Boolean = false,
    val validationErrors: List<String> = emptyList(),
    val isSubmitting: Boolean = false,
    val saved: Boolean = false,
    val preview: PreviewAttack.Output.Preview? = null,
    val characterName: String? = null,
)

class WeaponFormViewModel(
    private val addWeapon: AddWeapon,
    private val editWeapon: EditWeapon,
    getCharacterSheet: GetCharacterSheet,
    private val previewAttack: PreviewAttack,
    private val characterId: Uuid,
    private val weaponId: Uuid?,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel(), WeaponFormActions {

    private val _uiState = MutableStateFlow(WeaponFormUiState(isEdit = weaponId != null))
    val uiState: StateFlow<WeaponFormUiState> = _uiState.asStateFlow()
    private var previewJob: Job? = null

    init {
        if (weaponId == null) refreshPreview()
        viewModelScope.launch {
            val output = runCatching {
                withContext(ioDispatcher) { getCharacterSheet.execute(GetCharacterSheet.Input(characterId)) }
            }.getOrNull()
            val sheet = (output as? GetCharacterSheet.Output.Found)?.sheet
            if (weaponId == null) {
                _uiState.update { it.copy(characterName = sheet?.name) }
                return@launch
            }
            val weapon = sheet?.weapons?.firstOrNull { it.id == weaponId }
            _uiState.update { state ->
                val loaded = state.copy(characterName = sheet?.name)
                weapon?.let { loaded.populatedFrom(it) } ?: loaded.copy(validationErrors = listOf(WEAPON_NOT_FOUND))
            }
            if (weapon != null) refreshPreview()
        }
    }

    override fun onNameChange(value: String) = edit { it.copy(name = value) }
    override fun onDiceCountChange(value: String) = edit { it.copy(diceCount = value) }
    override fun onDieSizeChange(value: Int) = edit { it.copy(dieSize = value) }
    override fun onDamageTypeChange(value: String) = edit { it.copy(damageType = value) }
    override fun onAbilityChange(value: String) = edit { it.copy(ability = value) }
    override fun onMagicBonusChange(value: String) = edit { it.copy(magicBonus = value) }
    override fun onProficientChange(value: Boolean) = edit { it.copy(proficient = value) }

    private fun edit(transform: (WeaponFormUiState) -> WeaponFormUiState) {
        _uiState.update(transform)
        refreshPreview()
    }

    private fun refreshPreview() {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            val input = PreviewAttack.Input(characterId, _uiState.value.toWeaponInput())
            val output = runCatching { withContext(ioDispatcher) { previewAttack.execute(input) } }.getOrNull()
            _uiState.update { it.copy(preview = output as? PreviewAttack.Output.Preview) }
        }
    }

    override fun submit() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, validationErrors = emptyList()) }
            val input = _uiState.value.toWeaponInput()
            val errors = runCatching { withContext(ioDispatcher) { save(input) } }.getOrElse { listOf(UNEXPECTED_ERROR) }
            _uiState.update { it.copy(isSubmitting = false, saved = errors.isEmpty(), validationErrors = errors) }
        }
    }

    private fun save(input: WeaponInput): List<String> =
        if (weaponId == null) {
            when (val output = addWeapon.execute(AddWeapon.Input(characterId, input))) {
                is AddWeapon.Output.Added -> emptyList()
                is AddWeapon.Output.Invalid -> output.errors.map { it.message() }
                AddWeapon.Output.CharacterNotFound -> listOf(characterNotFound(characterId))
            }
        } else {
            when (val output = editWeapon.execute(EditWeapon.Input(characterId, weaponId, input))) {
                EditWeapon.Output.Edited -> emptyList()
                is EditWeapon.Output.Invalid -> output.errors.map { it.message() }
                EditWeapon.Output.CharacterNotFound -> listOf(characterNotFound(characterId))
                EditWeapon.Output.WeaponNotFound -> listOf(WEAPON_NOT_FOUND)
            }
        }

    class Factory(
        private val addWeapon: AddWeapon,
        private val editWeapon: EditWeapon,
        private val getCharacterSheet: GetCharacterSheet,
        private val previewAttack: PreviewAttack,
        private val characterId: Uuid,
        private val weaponId: Uuid?,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            WeaponFormViewModel(addWeapon, editWeapon, getCharacterSheet, previewAttack, characterId, weaponId) as T
    }
}

private fun WeaponFormUiState.populatedFrom(weapon: GetCharacterSheet.WeaponSummary) = copy(
    name = weapon.name,
    diceCount = weapon.diceCount.toString(),
    dieSize = weapon.dieSize,
    damageType = weapon.damageType,
    ability = weapon.ability,
    magicBonus = weapon.magicBonus.toString(),
    proficient = weapon.proficient,
)

private fun WeaponFormUiState.toWeaponInput() = WeaponInput(
    name = name,
    diceCount = diceCount.toIntOrNull() ?: 0,
    dieSize = dieSize,
    damageType = damageType,
    ability = ability,
    magicBonus = magicBonus.toIntOrNull() ?: -1,
    proficient = proficient,
)
