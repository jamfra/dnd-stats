package com.dndstats.android.ui.hitpoints

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.android.ui.ITEM_NOT_FOUND
import com.dndstats.android.ui.SLOT_ALREADY_USED
import com.dndstats.android.ui.UNEXPECTED_ERROR
import com.dndstats.android.ui.characterNotFound
import com.dndstats.android.ui.message
import com.dndstats.android.ui.noneLeft
import com.dndstats.usecases.items.UseItem
import com.dndstats.usecases.play.GainTemporaryHitPoints
import com.dndstats.usecases.play.Heal
import com.dndstats.usecases.play.HitPointChange
import com.dndstats.usecases.play.PreviewHitPoints
import com.dndstats.usecases.play.TakeDamage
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

data class HealingItem(val id: Uuid, val name: String, val average: Int)

data class HitPointFormUiState(
    val change: HitPointChange,
    val itemName: String? = null,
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
    val useItem: UseItem,
)

class HitPointFormViewModel(
    private val useCases: HitPointUseCases,
    private val characterId: Uuid,
    change: HitPointChange,
    private val item: HealingItem? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel(), HitPointFormActions {

    private val _uiState = MutableStateFlow(HitPointFormUiState(change, itemName = item?.name))
    val uiState: StateFlow<HitPointFormUiState> = _uiState.asStateFlow()
    private var previewJob: Job? = null

    init {
        if (item != null) onAmountChange(item.average.toString())
    }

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

    private fun save(change: HitPointChange, amount: Int): List<String> =
        if (item != null) useItem(item, amount) else changeHitPoints(change, amount)

    private fun useItem(item: HealingItem, amount: Int): List<String> =
        when (val output = useCases.useItem.execute(UseItem.Input(characterId, item.id, amount))) {
            UseItem.Output.Used -> emptyList()
            is UseItem.Output.Invalid -> output.errors.map { it.message() }
            UseItem.Output.NoneLeft -> listOf(noneLeft(item.name))
            UseItem.Output.SlotSpent -> listOf(SLOT_ALREADY_USED)
            UseItem.Output.NotUsable, UseItem.Output.NotFound -> listOf(ITEM_NOT_FOUND)
        }

    private fun changeHitPoints(change: HitPointChange, amount: Int): List<String> = when (change) {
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
        private val item: HealingItem?,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HitPointFormViewModel(useCases, characterId, change, item) as T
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
