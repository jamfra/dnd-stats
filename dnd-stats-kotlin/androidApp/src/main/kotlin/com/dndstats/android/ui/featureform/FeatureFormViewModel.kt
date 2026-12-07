package com.dndstats.android.ui.featureform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.android.ui.FEATURE_NOT_FOUND
import com.dndstats.android.ui.UNEXPECTED_ERROR
import com.dndstats.android.ui.characterNotFound
import com.dndstats.android.ui.message
import com.dndstats.usecases.AddFeature
import com.dndstats.usecases.DeleteFeature
import com.dndstats.usecases.EditFeature
import com.dndstats.usecases.FeatureInput
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.PreviewFeature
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

data class FeatureFormUiState(
    val name: String = "",
    val actionCost: String = FeatureInput.AVAILABLE_ACTION_COSTS.first(),
    val uses: String = FeatureInput.AVAILABLE_USES.first(),
    val fixedUses: String = "1",
    val ability: String = "Charisma",
    val recharge: String = FeatureInput.AVAILABLE_RECHARGES.first(),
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
)

class FeatureFormViewModel(
    private val useCases: FeatureFormUseCases,
    private val characterId: Uuid,
    private val featureId: Uuid?,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel(), FeatureFormActions {

    private val _uiState = MutableStateFlow(FeatureFormUiState(isEdit = featureId != null))
    val uiState: StateFlow<FeatureFormUiState> = _uiState.asStateFlow()
    private var previewJob: Job? = null

    init {
        if (featureId == null) refreshPreview()
        viewModelScope.launch {
            val output = runCatching {
                withContext(ioDispatcher) { useCases.getCharacterSheet.execute(GetCharacterSheet.Input(characterId)) }
            }.getOrNull()
            val sheet = (output as? GetCharacterSheet.Output.Found)?.sheet
            val feature = featureId?.let { id -> sheet?.features?.firstOrNull { it.id == id } }
            _uiState.update { state ->
                val named = state.copy(characterName = sheet?.name)
                when {
                    featureId == null -> named
                    feature == null -> named.copy(validationErrors = listOf(FEATURE_NOT_FOUND))
                    else -> named.populatedFrom(feature)
                }
            }
            if (feature != null) refreshPreview()
        }
    }

    override fun onNameChange(value: String) = edit { it.copy(name = value) }
    override fun onActionCostChange(value: String) = edit { it.copy(actionCost = value) }
    override fun onUsesChange(value: String) = edit { it.copy(uses = value) }
    override fun onFixedUsesChange(value: String) = edit { it.copy(fixedUses = value) }
    override fun onAbilityChange(value: String) = edit { it.copy(ability = value) }
    override fun onRechargeChange(value: String) = edit { it.copy(recharge = value) }

    override fun submit() = run { save(_uiState.value.toInput()) }

    override fun delete() {
        val id = featureId ?: return
        run {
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

    private fun refreshPreview() {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            val input = PreviewFeature.Input(characterId, _uiState.value.toInput())
            val output = runCatching { withContext(ioDispatcher) { useCases.previewFeature.execute(input) } }.getOrNull()
            _uiState.update { it.copy(preview = output as? PreviewFeature.Output.Preview) }
        }
    }

    private fun run(action: () -> List<String>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, validationErrors = emptyList()) }
            val errors = runCatching { withContext(ioDispatcher) { action() } }.getOrElse { listOf(UNEXPECTED_ERROR) }
            _uiState.update { it.copy(isSubmitting = false, saved = errors.isEmpty(), validationErrors = errors) }
        }
    }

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

private fun FeatureFormUiState.populatedFrom(feature: GetCharacterSheet.FeatureSummary) = copy(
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
