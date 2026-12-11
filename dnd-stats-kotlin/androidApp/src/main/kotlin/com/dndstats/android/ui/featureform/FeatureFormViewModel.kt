package com.dndstats.android.ui.featureform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.android.ui.FEATURE_NOT_FOUND
import com.dndstats.android.ui.FormController
import com.dndstats.android.ui.characterNotFound
import com.dndstats.android.ui.message
import com.dndstats.usecases.AbilityOption
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.RechargeOption
import com.dndstats.usecases.UsesOption
import com.dndstats.usecases.features.AddFeature
import com.dndstats.usecases.features.DeleteFeature
import com.dndstats.usecases.features.EditFeature
import com.dndstats.usecases.features.FeatureInput
import com.dndstats.usecases.features.GetFeature
import com.dndstats.usecases.features.PreviewFeature
import com.dndstats.usecases.sheet.FeatureSummary
import com.dndstats.usecases.sheet.GetCharacterSheet
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.uuid.Uuid

data class FeatureFormUiState(
    val name: String = "",
    val actionCost: ActionCostOption = ActionCostOption.ACTION,
    val uses: UsesOption = UsesOption.FIXED,
    val fixedUses: String = "1",
    val ability: AbilityOption = AbilityOption.CHARISMA,
    val recharge: RechargeOption = RechargeOption.SHORT_REST,
    val isEdit: Boolean = false,
    val characterName: String? = null,
    val preview: PreviewFeature.Output.Preview? = null,
    val validationErrors: List<String> = emptyList(),
    val isSubmitting: Boolean = false,
    val saved: Boolean = false,
)

class FeatureFormUseCases(
    val addFeature: AddFeature,
    val editFeature: EditFeature,
    val deleteFeature: DeleteFeature,
    val previewFeature: PreviewFeature,
    val getCharacterSheet: GetCharacterSheet,
    val getFeature: GetFeature,
)

class FeatureFormViewModel(
    private val useCases: FeatureFormUseCases,
    private val characterId: Uuid,
    private val featureId: Uuid?,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel(), FeatureFormActions {

    private val _uiState = MutableStateFlow(FeatureFormUiState(isEdit = featureId != null))
    val uiState: StateFlow<FeatureFormUiState> = _uiState.asStateFlow()
    private val form = FormController(_uiState, viewModelScope, ioDispatcher) {
        copy(isSubmitting = it.isSubmitting, saved = it.saved, validationErrors = it.validationErrors)
    }

    init {
        if (featureId == null) {
            refreshPreview()
            form.load(fetch = ::characterName, apply = { copy(characterName = it) })
        } else {
            form.load(
                fetch = { useCases.getFeature.execute(GetFeature.Input(characterId, featureId)) },
                apply = { output ->
                    when (output) {
                        is GetFeature.Output.Found -> populatedFrom(output.feature).copy(characterName = output.characterName)
                        GetFeature.Output.CharacterNotFound -> copy(validationErrors = listOf(characterNotFound(characterId)))
                        GetFeature.Output.FeatureNotFound, null -> copy(validationErrors = listOf(FEATURE_NOT_FOUND))
                    }
                },
                then = { refreshPreview() },
            )
        }
    }

    override fun onNameChange(value: String) = edit { it.copy(name = value) }
    override fun onActionCostChange(value: ActionCostOption) = edit { it.copy(actionCost = value) }
    override fun onUsesChange(value: UsesOption) = edit { it.copy(uses = value) }
    override fun onFixedUsesChange(value: String) = edit { it.copy(fixedUses = value) }
    override fun onAbilityChange(value: AbilityOption) = edit { it.copy(ability = value) }
    override fun onRechargeChange(value: RechargeOption) = edit { it.copy(recharge = value) }

    override fun submit() = form.submit { save(_uiState.value.toInput()) }

    override fun delete() {
        val id = featureId ?: return
        form.submit {
            when (useCases.deleteFeature.execute(DeleteFeature.Input(characterId, id))) {
                DeleteFeature.Output.Deleted -> emptyList()
                DeleteFeature.Output.CharacterNotFound -> listOf(characterNotFound(characterId))
                DeleteFeature.Output.FeatureNotFound -> listOf(FEATURE_NOT_FOUND)
            }
        }
    }

    private fun edit(transform: (FeatureFormUiState) -> FeatureFormUiState) {
        _uiState.update(transform)
        refreshPreview()
    }

    private fun characterName() =
        (useCases.getCharacterSheet.execute(GetCharacterSheet.Input(characterId)) as? GetCharacterSheet.Output.Found)?.sheet?.name

    private fun refreshPreview() = form.preview(compute = ::preview, apply = { copy(preview = it) })

    private fun preview(state: FeatureFormUiState) =
        useCases.previewFeature.execute(PreviewFeature.Input(characterId, state.toInput())) as? PreviewFeature.Output.Preview

    private fun save(input: FeatureInput): List<String> =
        if (featureId == null) {
            when (val output = useCases.addFeature.execute(AddFeature.Input(characterId, input))) {
                is AddFeature.Output.Added -> emptyList()
                is AddFeature.Output.Invalid -> output.errors.map { it.message() }
                AddFeature.Output.CharacterNotFound -> listOf(characterNotFound(characterId))
            }
        } else {
            when (val output = useCases.editFeature.execute(EditFeature.Input(characterId, featureId, input))) {
                EditFeature.Output.Edited -> emptyList()
                is EditFeature.Output.Invalid -> output.errors.map { it.message() }
                EditFeature.Output.CharacterNotFound -> listOf(characterNotFound(characterId))
                EditFeature.Output.FeatureNotFound -> listOf(FEATURE_NOT_FOUND)
            }
        }

    class Factory(
        private val useCases: FeatureFormUseCases,
        private val characterId: Uuid,
        private val featureId: Uuid?,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FeatureFormViewModel(useCases, characterId, featureId) as T
    }
}

private fun FeatureFormUiState.populatedFrom(feature: FeatureSummary) = copy(
    name = feature.name,
    actionCost = feature.actionCost,
    uses = feature.uses,
    fixedUses = feature.fixedUses.toString(),
    ability = feature.ability,
    recharge = feature.recharge,
)

private fun FeatureFormUiState.toInput() = FeatureInput(
    name = name,
    actionCost = actionCost,
    uses = uses,
    fixedUses = fixedUses.trim().toIntOrNull() ?: 0,
    ability = ability,
    recharge = recharge,
)
