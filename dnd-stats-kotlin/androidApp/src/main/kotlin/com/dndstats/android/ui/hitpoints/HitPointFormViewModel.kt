package com.dndstats.android.ui.hitpoints

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.android.ui.UNEXPECTED_ERROR
import com.dndstats.android.ui.characterNotFound
import com.dndstats.android.ui.message
import com.dndstats.usecases.GainTemporaryHitPoints
import com.dndstats.usecases.Heal
import com.dndstats.usecases.HitPointChange
import com.dndstats.usecases.PreviewHitPoints
import com.dndstats.usecases.TakeDamage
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

data class HitPointFormUiState(
    val change: HitPointChange,
    val amount: String = "",
    val preview: String? = null,
    val validationErrors: List<String> = emptyList(),
    val isSubmitting: Boolean = false,
    val applied: Boolean = false,
) {
    val isDamage: Boolean get() = change == HitPointChange.DAMAGE
}

class HitPointUseCases(
    val takeDamage: TakeDamage,
    val heal: Heal,
    val gainTemporaryHitPoints: GainTemporaryHitPoints,
    val previewHitPoints: PreviewHitPoints,
)

class HitPointFormViewModel(
    private val useCases: HitPointUseCases,
    private val characterId: Uuid,
    change: HitPointChange,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel(), HitPointFormActions {

    private val _uiState = MutableStateFlow(HitPointFormUiState(change))
    val uiState: StateFlow<HitPointFormUiState> = _uiState.asStateFlow()
    private var previewJob: Job? = null

    override fun onAmountChange(value: String) = edit { it.copy(amount = value, validationErrors = emptyList()) }

    override fun onChangeTypeChange(change: HitPointChange) = edit {
        it.copy(change = change, validationErrors = emptyList())
    }

    override fun apply() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val errors = runCatching { withContext(ioDispatcher) { save(state.change, state.parsedAmount()) } }
                .getOrElse { listOf(UNEXPECTED_ERROR) }
            _uiState.update { it.copy(isSubmitting = false, applied = errors.isEmpty(), validationErrors = errors) }
        }
    }

    private fun edit(transform: (HitPointFormUiState) -> HitPointFormUiState) {
        _uiState.update(transform)
        previewJob?.cancel()
        val state = _uiState.value
        previewJob = viewModelScope.launch {
            val input = PreviewHitPoints.Input(characterId, state.change, state.parsedAmount())
            val output = runCatching { withContext(ioDispatcher) { useCases.previewHitPoints.execute(input) } }.getOrNull()
            _uiState.update { it.copy(preview = (output as? PreviewHitPoints.Output.Preview)?.describe(state.change)) }
        }
    }

    private fun save(change: HitPointChange, amount: Int): List<String> = when (change) {
        HitPointChange.DAMAGE -> when (val output = useCases.takeDamage.execute(TakeDamage.Input(characterId, amount))) {
            TakeDamage.Output.Applied -> emptyList()
            is TakeDamage.Output.Invalid -> output.errors.map { it.message() }
            TakeDamage.Output.NotFound -> listOf(characterNotFound(characterId))
        }
        HitPointChange.HEALING -> when (val output = useCases.heal.execute(Heal.Input(characterId, amount))) {
            Heal.Output.Applied -> emptyList()
            is Heal.Output.Invalid -> output.errors.map { it.message() }
            Heal.Output.NotFound -> listOf(characterNotFound(characterId))
        }
        HitPointChange.TEMPORARY_HIT_POINTS -> {
            val input = GainTemporaryHitPoints.Input(characterId, amount)
            when (val output = useCases.gainTemporaryHitPoints.execute(input)) {
                GainTemporaryHitPoints.Output.Applied -> emptyList()
                is GainTemporaryHitPoints.Output.Invalid -> output.errors.map { it.message() }
                GainTemporaryHitPoints.Output.NotFound -> listOf(characterNotFound(characterId))
            }
        }
    }

    class Factory(
        private val useCases: HitPointUseCases,
        private val characterId: Uuid,
        private val change: HitPointChange,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HitPointFormViewModel(useCases, characterId, change) as T
    }
}

private fun HitPointFormUiState.parsedAmount(): Int = amount.trim().toIntOrNull() ?: 0

private fun PreviewHitPoints.Output.Preview.describe(change: HitPointChange): String = when (change) {
    HitPointChange.TEMPORARY_HIT_POINTS -> "temp ${before.temporary} → ${after.temporary}"
    else -> {
        val hp = "${before.current} → ${after.current}"
        if (before.temporary != after.temporary) "$hp · temp ${before.temporary} → ${after.temporary}" else hp
    }
}
