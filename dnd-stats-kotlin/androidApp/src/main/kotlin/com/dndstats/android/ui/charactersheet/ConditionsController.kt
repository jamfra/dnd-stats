package com.dndstats.android.ui.charactersheet

import com.dndstats.android.ui.UNEXPECTED_ERROR
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.uuid.Uuid

class ConditionsController(
    useCases: ConditionUseCases,
    characterId: Uuid,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val updateState: ((ConditionsUiState) -> ConditionsUiState) -> Unit,
    private val reload: () -> Unit,
) : ConditionActions {
    private val commands = ConditionCommands(useCases, characterId)

    override fun openAddSheet() = updateState { it.copy(addSheetOpen = true, error = null) }

    override fun closeAddSheet() = updateState { it.copy(addSheetOpen = false, error = null) }

    override fun add(condition: String) = run(closeSheet) { commands.addCondition(condition) }

    override fun startExhaustion() = run(closeSheet) { commands.exhaustion(1) }

    override fun setExhaustion(level: Int) = run({ it }) { commands.exhaustion(level) }

    override fun startConcentrating(label: String) = run(closeSheet) { commands.concentrate(label) }

    override fun remove(chip: ConditionChip) = run({ it.copy(removed = chip) }) {
        when (chip) {
            is ConditionChip.Condition -> commands.removeCondition(chip.name)
            is ConditionChip.Exhaustion -> commands.exhaustion(0)
            is ConditionChip.Concentration -> commands.stopConcentrating()
        }
    }

    override fun undo(chip: ConditionChip) = run({ it.copy(removed = null) }) {
        when (chip) {
            is ConditionChip.Condition -> commands.addCondition(chip.name)
            is ConditionChip.Exhaustion -> commands.exhaustion(chip.level)
            is ConditionChip.Concentration -> commands.concentrate(chip.spell.orEmpty())
        }
    }

    override fun clearUndo() = updateState { it.copy(removed = null) }

    private fun run(onSuccess: (ConditionsUiState) -> ConditionsUiState, action: () -> String?) {
        scope.launch {
            val error = runCatching { withContext(ioDispatcher) { action() } }.getOrElse { UNEXPECTED_ERROR }
            if (error == null) {
                updateState(onSuccess)
                reload()
            } else {
                updateState { it.copy(error = error) }
            }
        }
    }

    private companion object {
        val closeSheet: (ConditionsUiState) -> ConditionsUiState = { it.copy(addSheetOpen = false, error = null) }
    }
}
