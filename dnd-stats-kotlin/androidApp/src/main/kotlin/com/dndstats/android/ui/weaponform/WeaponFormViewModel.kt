package com.dndstats.android.ui.weaponform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.usecases.AddWeapon
import com.dndstats.usecases.EditWeapon
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.ValidationException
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
                runCatching {
                    withContext(ioDispatcher) {
                        getCharacterSheet.execute(GetCharacterSheet.Input(Uuid.parse(characterId))).sheet.weapons
                    }.first { it.id == weaponId }
                }.fold(
                    onSuccess = { weapon ->
                        _uiState.update {
                            it.copy(
                                name = weapon.name,
                                diceCount = weapon.diceCount.toString(),
                                dieSize = weapon.dieSize,
                                damageType = weapon.damageType,
                                ability = weapon.ability,
                                magicBonus = weapon.magicBonus.toString(),
                                proficient = weapon.proficient,
                            )
                        }
                    },
                    onFailure = { _uiState.update { it.copy(validationErrors = listOf("Weapon not found")) } },
                )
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
            val state = _uiState.value
            val input = WeaponInput(
                name = state.name,
                diceCount = state.diceCount.toIntOrNull() ?: 0,
                dieSize = state.dieSize,
                damageType = state.damageType,
                ability = state.ability,
                magicBonus = state.magicBonus.toIntOrNull() ?: -1,
                proficient = state.proficient,
            )
            runCatching {
                val characterUuid = Uuid.parse(characterId)
                withContext(ioDispatcher) {
                    if (weaponId == null) {
                        addWeapon.execute(AddWeapon.Input(characterUuid, input))
                    } else {
                        editWeapon.execute(EditWeapon.Input(characterUuid, Uuid.parse(weaponId), input))
                    }
                }
            }.fold(
                onSuccess = { _uiState.update { it.copy(isSubmitting = false, saved = true) } },
                onFailure = { e ->
                    val errors = when (e) {
                        is ValidationException -> e.errors
                        else -> listOf(e.message ?: "An unexpected error occurred")
                    }
                    _uiState.update { it.copy(isSubmitting = false, validationErrors = errors) }
                },
            )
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
