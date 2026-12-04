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
import com.dndstats.usecases.WeaponInput
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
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
)

class WeaponFormViewModel(
    private val addWeapon: AddWeapon,
    private val editWeapon: EditWeapon,
    getCharacterSheet: GetCharacterSheet,
    private val characterId: String,
    private val weaponId: String?,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WeaponFormUiState(isEdit = weaponId != null))
    val uiState: StateFlow<WeaponFormUiState> = _uiState.asStateFlow()

    init {
        if (weaponId != null) {
            viewModelScope.launch {
                val output = runCatching {
                    withContext(
                        ioDispatcher
                    ) { getCharacterSheet.execute(GetCharacterSheet.Input(Uuid.parse(characterId))) }
                }.getOrNull()
                val weapon = when (output) {
                    is GetCharacterSheet.Output.Found -> output.sheet.weapons.firstOrNull { it.id == weaponId }
                    GetCharacterSheet.Output.NotFound, null -> null
                }
                _uiState.update { state ->
                    weapon?.let { state.populatedFrom(it) } ?: state.copy(validationErrors = listOf(WEAPON_NOT_FOUND))
                }
            }
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value) }
    fun onDiceCountChange(value: String) = _uiState.update { it.copy(diceCount = value) }
    fun onDieSizeChange(value: Int) = _uiState.update { it.copy(dieSize = value) }
    fun onDamageTypeChange(value: String) = _uiState.update { it.copy(damageType = value) }
    fun onAbilityChange(value: String) = _uiState.update { it.copy(ability = value) }
    fun onMagicBonusChange(value: String) = _uiState.update { it.copy(magicBonus = value) }
    fun onProficientChange(value: Boolean) = _uiState.update { it.copy(proficient = value) }

    fun submit() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, validationErrors = emptyList()) }
            val input = _uiState.value.toWeaponInput()
            val errors = runCatching { withContext(ioDispatcher) { save(input) } }.getOrElse { listOf(UNEXPECTED_ERROR) }
            _uiState.update { it.copy(isSubmitting = false, saved = errors.isEmpty(), validationErrors = errors) }
        }
    }

    private fun save(input: WeaponInput): List<String> {
        val characterUuid = Uuid.parse(characterId)
        return if (weaponId == null) {
            when (val output = addWeapon.execute(AddWeapon.Input(characterUuid, input))) {
                is AddWeapon.Output.Added -> emptyList()
                is AddWeapon.Output.Invalid -> output.errors.map { it.message() }
                AddWeapon.Output.CharacterNotFound -> listOf(characterNotFound(characterId))
            }
        } else {
            when (val output = editWeapon.execute(EditWeapon.Input(characterUuid, Uuid.parse(weaponId), input))) {
                EditWeapon.Output.Edited -> emptyList()
                is EditWeapon.Output.Invalid -> output.errors.map { it.message() }
                EditWeapon.Output.CharacterNotFound -> listOf(characterNotFound(characterId))
                EditWeapon.Output.WeaponNotFound -> listOf(WEAPON_NOT_FOUND)
            }
        }
    }

    class Factory(
        private val addWeapon: AddWeapon,
        private val editWeapon: EditWeapon,
        private val getCharacterSheet: GetCharacterSheet,
        private val characterId: String,
        private val weaponId: String?,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            WeaponFormViewModel(addWeapon, editWeapon, getCharacterSheet, characterId, weaponId) as T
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
