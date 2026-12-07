package com.dndstats.android.ui.itemform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.android.ui.ITEM_NOT_FOUND
import com.dndstats.android.ui.UNEXPECTED_ERROR
import com.dndstats.android.ui.characterNotFound
import com.dndstats.android.ui.message
import com.dndstats.usecases.AddItem
import com.dndstats.usecases.DeleteItem
import com.dndstats.usecases.EditItem
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.ItemInput
import com.dndstats.usecases.PreviewItem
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

data class ItemFormUiState(
    val name: String = "",
    val count: String = "1",
    val actionCost: String? = null,
    val heals: Boolean = false,
    val healingDiceCount: String = "1",
    val healingDieSize: Int = ItemInput.AVAILABLE_HEALING_DIE_SIZES.first(),
    val healingBonus: String = "0",
    val isEdit: Boolean = false,
    val preview: PreviewItem.Output.Preview? = null,
    val validationErrors: List<String> = emptyList(),
    val isSubmitting: Boolean = false,
    val saved: Boolean = false,
)

class ItemFormUseCases(
    val addItem: AddItem,
    val editItem: EditItem,
    val deleteItem: DeleteItem,
    val previewItem: PreviewItem,
    val getCharacterSheet: GetCharacterSheet,
)

class ItemFormViewModel(
    private val useCases: ItemFormUseCases,
    private val characterId: Uuid,
    private val itemId: Uuid?,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel(), ItemFormActions {

    private val _uiState = MutableStateFlow(ItemFormUiState(isEdit = itemId != null))
    val uiState: StateFlow<ItemFormUiState> = _uiState.asStateFlow()
    private var previewJob: Job? = null

    init {
        if (itemId != null) {
            viewModelScope.launch {
                val output = runCatching {
                    withContext(ioDispatcher) { useCases.getCharacterSheet.execute(GetCharacterSheet.Input(characterId)) }
                }.getOrNull()
                val item = (output as? GetCharacterSheet.Output.Found)?.sheet?.items?.firstOrNull { it.id == itemId }
                edit { state -> item?.let { state.populatedFrom(it) } ?: state.copy(validationErrors = listOf(ITEM_NOT_FOUND)) }
            }
        }
    }

    override fun onNameChange(value: String) = edit { it.copy(name = value) }
    override fun onCountChange(value: String) = edit { it.copy(count = value) }
    override fun onActionCostChange(value: String?) = edit { it.copy(actionCost = value) }
    override fun onHealsChange(value: Boolean) = edit { it.copy(heals = value) }
    override fun onHealingDiceCountChange(value: String) = edit { it.copy(healingDiceCount = value) }
    override fun onHealingDieSizeChange(value: Int) = edit { it.copy(healingDieSize = value) }
    override fun onHealingBonusChange(value: String) = edit { it.copy(healingBonus = value) }

    override fun submit() = run { save(_uiState.value.toInput()) }

    override fun delete() {
        val id = itemId ?: return
        run {
            when (useCases.deleteItem.execute(DeleteItem.Input(characterId, id))) {
                DeleteItem.Output.Deleted -> emptyList()
                DeleteItem.Output.CharacterNotFound -> listOf(characterNotFound(characterId))
                DeleteItem.Output.ItemNotFound -> listOf(ITEM_NOT_FOUND)
            }
        }
    }

    private fun edit(transform: (ItemFormUiState) -> ItemFormUiState) {
        _uiState.update(transform)
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            val input = PreviewItem.Input(_uiState.value.toInput())
            val output = runCatching { withContext(ioDispatcher) { useCases.previewItem.execute(input) } }.getOrNull()
            _uiState.update { it.copy(preview = output as? PreviewItem.Output.Preview) }
        }
    }

    private fun run(action: () -> List<String>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, validationErrors = emptyList()) }
            val errors = runCatching { withContext(ioDispatcher) { action() } }.getOrElse { listOf(UNEXPECTED_ERROR) }
            _uiState.update { it.copy(isSubmitting = false, saved = errors.isEmpty(), validationErrors = errors) }
        }
    }

    private fun save(input: ItemInput): List<String> =
        if (itemId == null) {
            when (val output = useCases.addItem.execute(AddItem.Input(characterId, input))) {
                is AddItem.Output.Added -> emptyList()
                is AddItem.Output.Invalid -> output.errors.map { it.message() }
                AddItem.Output.CharacterNotFound -> listOf(characterNotFound(characterId))
            }
        } else {
            when (val output = useCases.editItem.execute(EditItem.Input(characterId, itemId, input))) {
                EditItem.Output.Edited -> emptyList()
                is EditItem.Output.Invalid -> output.errors.map { it.message() }
                EditItem.Output.CharacterNotFound -> listOf(characterNotFound(characterId))
                EditItem.Output.ItemNotFound -> listOf(ITEM_NOT_FOUND)
            }
        }

    class Factory(
        private val useCases: ItemFormUseCases,
        private val characterId: Uuid,
        private val itemId: Uuid?,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ItemFormViewModel(useCases, characterId, itemId) as T
    }
}

private fun ItemFormUiState.populatedFrom(item: GetCharacterSheet.ItemSummary) = copy(
    name = item.name,
    count = item.count.toString(),
    actionCost = item.actionCost,
    heals = item.healingDiceCount != null,
    healingDiceCount = (item.healingDiceCount ?: 1).toString(),
    healingDieSize = item.healingDieSize ?: ItemInput.AVAILABLE_HEALING_DIE_SIZES.first(),
    healingBonus = (item.healingBonus ?: 0).toString(),
)

private fun ItemFormUiState.toInput() = ItemInput(
    name = name,
    count = count.trim().toIntOrNull() ?: -1,
    actionCost = actionCost,
    healingDiceCount = if (heals) healingDiceCount.trim().toIntOrNull() ?: 0 else null,
    healingDieSize = healingDieSize,
    healingBonus = if (heals) healingBonus.trim().toIntOrNull() ?: -1 else 0,
)
