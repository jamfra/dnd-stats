package com.dndstats.android.ui.itemform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.android.ui.FormController
import com.dndstats.android.ui.ITEM_NOT_FOUND
import com.dndstats.android.ui.characterNotFound
import com.dndstats.android.ui.message
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.items.AddItem
import com.dndstats.usecases.items.DeleteItem
import com.dndstats.usecases.items.EditItem
import com.dndstats.usecases.items.GetItem
import com.dndstats.usecases.items.ItemInput
import com.dndstats.usecases.items.PreviewItem
import com.dndstats.usecases.sheet.ItemSummary
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.uuid.Uuid

data class ItemFormUiState(
    val name: String = "",
    val count: String = "1",
    val actionCost: ActionCostOption? = null,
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
    val getItem: GetItem,
)

class ItemFormViewModel(
    private val useCases: ItemFormUseCases,
    private val characterId: Uuid,
    private val itemId: Uuid?,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel(), ItemFormActions {

    private val _uiState = MutableStateFlow(ItemFormUiState(isEdit = itemId != null))
    val uiState: StateFlow<ItemFormUiState> = _uiState.asStateFlow()
    private val form = FormController(_uiState, viewModelScope, ioDispatcher) {
        copy(isSubmitting = it.isSubmitting, saved = it.saved, validationErrors = it.validationErrors)
    }

    init {
        if (itemId != null) {
            form.load(
                fetch = { useCases.getItem.execute(GetItem.Input(characterId, itemId)) },
                apply = { output ->
                    when (output) {
                        is GetItem.Output.Found -> populatedFrom(output.item)
                        GetItem.Output.CharacterNotFound -> copy(validationErrors = listOf(characterNotFound(characterId)))
                        GetItem.Output.ItemNotFound, null -> copy(validationErrors = listOf(ITEM_NOT_FOUND))
                    }
                },
                then = { refreshPreview() },
            )
        }
    }

    override fun onNameChange(value: String) = edit { it.copy(name = value) }
    override fun onCountChange(value: String) = edit { it.copy(count = value) }
    override fun onActionCostChange(value: ActionCostOption?) = edit { it.copy(actionCost = value) }
    override fun onHealsChange(value: Boolean) = edit { it.copy(heals = value) }
    override fun onHealingDiceCountChange(value: String) = edit { it.copy(healingDiceCount = value) }
    override fun onHealingDieSizeChange(value: Int) = edit { it.copy(healingDieSize = value) }
    override fun onHealingBonusChange(value: String) = edit { it.copy(healingBonus = value) }

    override fun submit() = form.submit { save(_uiState.value.toInput()) }

    override fun delete() {
        val id = itemId ?: return
        form.submit {
            when (useCases.deleteItem.execute(DeleteItem.Input(characterId, id))) {
                DeleteItem.Output.Deleted -> emptyList()
                DeleteItem.Output.CharacterNotFound -> listOf(characterNotFound(characterId))
                DeleteItem.Output.ItemNotFound -> listOf(ITEM_NOT_FOUND)
            }
        }
    }

    private fun edit(transform: (ItemFormUiState) -> ItemFormUiState) {
        _uiState.update(transform)
        refreshPreview()
    }

    private fun refreshPreview() = form.preview(
        compute = { useCases.previewItem.execute(PreviewItem.Input(it.toInput())) as? PreviewItem.Output.Preview },
        apply = { copy(preview = it) },
    )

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

private fun ItemFormUiState.populatedFrom(item: ItemSummary) = copy(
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
