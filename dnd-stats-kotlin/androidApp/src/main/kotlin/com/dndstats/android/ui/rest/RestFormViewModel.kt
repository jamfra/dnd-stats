package com.dndstats.android.ui.rest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dndstats.android.ui.NO_HIT_DICE_LEFT
import com.dndstats.android.ui.UNEXPECTED_ERROR
import com.dndstats.android.ui.characterNotFound
import com.dndstats.android.ui.message
import com.dndstats.usecases.rest.LongRest
import com.dndstats.usecases.rest.PreviewRest
import com.dndstats.usecases.rest.RestKind
import com.dndstats.usecases.rest.RestOutcome
import com.dndstats.usecases.rest.ShortRest
import com.dndstats.usecases.sheet.GetCharacterSheet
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

data class RestFormUiState(
    val kind: RestKind = RestKind.SHORT,
    val rolls: List<String> = emptyList(),
    val hitDieSize: Int = 0,
    val hitDiceRemaining: Int = 0,
    val constitutionModifier: Int = 0,
    val preview: RestOutcome? = null,
    val validationErrors: List<String> = emptyList(),
    val isSubmitting: Boolean = false,
    val rested: Boolean = false,
) {
    val canSpendHitDie: Boolean get() = kind == RestKind.SHORT && rolls.size < hitDiceRemaining
    val averageRoll: Int get() = hitDieSize / 2 + 1
}

class RestUseCases(
    val shortRest: ShortRest,
    val longRest: LongRest,
    val previewRest: PreviewRest,
    val getCharacterSheet: GetCharacterSheet,
)

class RestFormViewModel(
    private val useCases: RestUseCases,
    private val characterId: Uuid,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel(), RestFormActions {

    private val _uiState = MutableStateFlow(RestFormUiState())
    val uiState: StateFlow<RestFormUiState> = _uiState.asStateFlow()
    private var previewJob: Job? = null

    init {
        viewModelScope.launch {
            val output = runCatching {
                withContext(ioDispatcher) { useCases.getCharacterSheet.execute(GetCharacterSheet.Input(characterId)) }
            }.getOrNull()
            val sheet = (output as? GetCharacterSheet.Output.Found)?.sheet
            edit { state ->
                if (sheet == null) {
                    state.copy(validationErrors = listOf(characterNotFound(characterId)))
                } else {
                    state.copy(
                        hitDieSize = sheet.hitDice.dieSize,
                        hitDiceRemaining = sheet.hitDice.remaining,
                        constitutionModifier = sheet.abilityScores["constitution"]?.modifier ?: 0,
                    )
                }
            }
        }
    }

    override fun onKindChange(kind: RestKind) = edit { it.copy(kind = kind, validationErrors = emptyList()) }

    override fun spendHitDie() = edit { if (it.canSpendHitDie) it.copy(rolls = it.rolls + "") else it }

    override fun onRollChange(index: Int, value: String) =
        edit {
            it.copy(rolls = it.rolls.mapIndexed { i, roll -> if (i == index) value else roll }, validationErrors = emptyList())
        }

    override fun removeRoll(index: Int) = edit { it.copy(rolls = it.rolls.filterIndexed { i, _ -> i != index }) }

    override fun confirm() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val errors = runCatching { withContext(ioDispatcher) { rest(state) } }.getOrElse { listOf(UNEXPECTED_ERROR) }
            _uiState.update { it.copy(isSubmitting = false, rested = errors.isEmpty(), validationErrors = errors) }
        }
    }

    private fun edit(transform: (RestFormUiState) -> RestFormUiState) {
        _uiState.update(transform)
        previewJob?.cancel()
        val state = _uiState.value
        previewJob = viewModelScope.launch {
            val input = PreviewRest.Input(characterId, state.kind, state.parsedRolls())
            val output = runCatching { withContext(ioDispatcher) { useCases.previewRest.execute(input) } }.getOrNull()
            _uiState.update { it.copy(preview = (output as? PreviewRest.Output.Preview)?.summary) }
        }
    }

    private fun rest(state: RestFormUiState): List<String> = when (state.kind) {
        RestKind.LONG -> when (useCases.longRest.execute(LongRest.Input(characterId))) {
            is LongRest.Output.Rested -> emptyList()
            LongRest.Output.NotFound -> listOf(characterNotFound(characterId))
        }
        RestKind.SHORT -> when (val output = useCases.shortRest.execute(ShortRest.Input(characterId, state.parsedRolls()))) {
            is ShortRest.Output.Rested -> emptyList()
            is ShortRest.Output.Invalid -> output.errors.map { it.message() }
            ShortRest.Output.NoHitDiceLeft -> listOf(NO_HIT_DICE_LEFT)
            ShortRest.Output.NotFound -> listOf(characterNotFound(characterId))
        }
    }

    class Factory(private val useCases: RestUseCases, private val characterId: Uuid) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = RestFormViewModel(useCases, characterId) as T
    }
}

private fun RestFormUiState.parsedRolls(): List<Int> = rolls.map { it.trim().toIntOrNull() ?: 0 }
