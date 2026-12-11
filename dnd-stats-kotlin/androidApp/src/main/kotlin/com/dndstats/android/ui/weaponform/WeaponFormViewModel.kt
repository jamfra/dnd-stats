package com.dndstats.android.ui.weaponform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.android.ui.FormController
import com.dndstats.android.ui.WEAPON_NOT_FOUND
import com.dndstats.android.ui.characterNotFound
import com.dndstats.android.ui.message
import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.WeaponAbilityOption
import com.dndstats.usecases.sheet.GetCharacterSheet
import com.dndstats.usecases.sheet.WeaponSummary
import com.dndstats.usecases.weapons.AddWeapon
import com.dndstats.usecases.weapons.EditWeapon
import com.dndstats.usecases.weapons.GetWeapon
import com.dndstats.usecases.weapons.PreviewAttack
import com.dndstats.usecases.weapons.WeaponInput
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.uuid.Uuid

data class WeaponFormUiState(
    val name: String = "",
    val diceCount: String = "1",
    val dieSize: Int = 8,
    val damageType: DamageTypeOption? = null,
    val ability: WeaponAbilityOption = WeaponAbilityOption.STRENGTH,
    val magicBonus: String = "0",
    val proficient: Boolean = true,
    val isEdit: Boolean = false,
    val validationErrors: List<String> = emptyList(),
    val isSubmitting: Boolean = false,
    val saved: Boolean = false,
    val preview: PreviewAttack.Output.Preview? = null,
    val characterName: String? = null,
)

class WeaponFormUseCases(
    val addWeapon: AddWeapon,
    val editWeapon: EditWeapon,
    val getCharacterSheet: GetCharacterSheet,
    val getWeapon: GetWeapon,
    val previewAttack: PreviewAttack,
)

class WeaponFormViewModel(
    private val useCases: WeaponFormUseCases,
    private val characterId: Uuid,
    private val weaponId: Uuid?,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel(), WeaponFormActions {

    private val _uiState = MutableStateFlow(WeaponFormUiState(isEdit = weaponId != null))
    val uiState: StateFlow<WeaponFormUiState> = _uiState.asStateFlow()
    private val form = FormController(_uiState, viewModelScope, ioDispatcher) {
        copy(isSubmitting = it.isSubmitting, saved = it.saved, validationErrors = it.validationErrors)
    }

    init {
        if (weaponId == null) {
            refreshPreview()
            form.load(fetch = ::characterName, apply = { copy(characterName = it) })
        } else {
            form.load(
                fetch = { useCases.getWeapon.execute(GetWeapon.Input(characterId, weaponId)) },
                apply = { output ->
                    when (output) {
                        is GetWeapon.Output.Found -> populatedFrom(output.weapon).copy(characterName = output.characterName)
                        GetWeapon.Output.CharacterNotFound -> copy(validationErrors = listOf(characterNotFound(characterId)))
                        GetWeapon.Output.WeaponNotFound, null -> copy(validationErrors = listOf(WEAPON_NOT_FOUND))
                    }
                },
                then = { refreshPreview() },
            )
        }
    }

    override fun onNameChange(value: String) = edit { it.copy(name = value) }
    override fun onDiceCountChange(value: String) = edit { it.copy(diceCount = value) }
    override fun onDieSizeChange(value: Int) = edit { it.copy(dieSize = value) }
    override fun onDamageTypeChange(value: DamageTypeOption) = edit { it.copy(damageType = value) }
    override fun onAbilityChange(value: WeaponAbilityOption) = edit { it.copy(ability = value) }
    override fun onMagicBonusChange(value: String) = edit { it.copy(magicBonus = value) }
    override fun onProficientChange(value: Boolean) = edit { it.copy(proficient = value) }

    override fun submit() = form.submit { save(_uiState.value.toWeaponInput()) }

    private fun edit(transform: (WeaponFormUiState) -> WeaponFormUiState) {
        _uiState.update(transform)
        refreshPreview()
    }

    private fun refreshPreview() = form.preview(compute = ::preview, apply = { copy(preview = it) })

    private fun characterName() =
        (useCases.getCharacterSheet.execute(GetCharacterSheet.Input(characterId)) as? GetCharacterSheet.Output.Found)?.sheet?.name

    private fun preview(state: WeaponFormUiState) =
        useCases.previewAttack.execute(PreviewAttack.Input(characterId, state.toWeaponInput())) as? PreviewAttack.Output.Preview

    private fun save(input: WeaponInput): List<String> =
        if (weaponId == null) {
            when (val output = useCases.addWeapon.execute(AddWeapon.Input(characterId, input))) {
                is AddWeapon.Output.Added -> emptyList()
                is AddWeapon.Output.Invalid -> output.errors.map { it.message() }
                AddWeapon.Output.CharacterNotFound -> listOf(characterNotFound(characterId))
            }
        } else {
            when (val output = useCases.editWeapon.execute(EditWeapon.Input(characterId, weaponId, input))) {
                EditWeapon.Output.Edited -> emptyList()
                is EditWeapon.Output.Invalid -> output.errors.map { it.message() }
                EditWeapon.Output.CharacterNotFound -> listOf(characterNotFound(characterId))
                EditWeapon.Output.WeaponNotFound -> listOf(WEAPON_NOT_FOUND)
            }
        }

    class Factory(
        private val useCases: WeaponFormUseCases,
        private val characterId: Uuid,
        private val weaponId: Uuid?,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = WeaponFormViewModel(useCases, characterId, weaponId) as T
    }
}

private fun WeaponFormUiState.populatedFrom(weapon: WeaponSummary) = copy(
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
