package com.dndstats.android.ui.rest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.FormTextField
import com.dndstats.android.ui.components.LedgerButton
import com.dndstats.android.ui.components.LedgerOutlinedButton
import com.dndstats.android.ui.components.SectionHeader
import com.dndstats.android.ui.components.SegmentedControl
import com.dndstats.android.ui.components.ValidationErrors
import com.dndstats.android.ui.components.signed
import com.dndstats.android.ui.theme.LedgerText
import com.dndstats.usecases.rest.RestKind
import com.dndstats.usecases.rest.RestOutcome

private val KIND_OPTIONS = listOf(RestKind.SHORT to "Short", RestKind.LONG to "Long")
private val ORDINALS = listOf("1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "8th", "9th")

interface RestFormActions {
    fun onKindChange(kind: RestKind)
    fun spendHitDie()
    fun onRollChange(index: Int, value: String)
    fun removeRoll(index: Int)
    fun confirm()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestSheet(viewModel: RestFormViewModel, onDismiss: () -> Unit, onRested: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.rested) {
        if (uiState.rested) onRested()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RectangleShape,
    ) {
        RestContent(uiState, viewModel)
    }
}

@Composable
fun RestContent(uiState: RestFormUiState, actions: RestFormActions) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
            .imePadding()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Rest", style = MaterialTheme.typography.titleLarge)
        SegmentedControl(KIND_OPTIONS, uiState.kind, actions::onKindChange, Modifier.fillMaxWidth())
        if (uiState.kind == RestKind.SHORT) HitDiceRolls(uiState, actions)
        ValidationErrors(uiState.validationErrors)
        uiState.preview?.let { RestPreview(it) }
        LedgerButton(onClick = actions::confirm, enabled = !uiState.isSubmitting, modifier = Modifier.fillMaxWidth()) {
            Text("Confirm")
        }
    }
}

@Composable
private fun HitDiceRolls(uiState: RestFormUiState, actions: RestFormActions) {
    uiState.rolls.forEachIndexed { index, roll ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FormTextField(
                value = roll,
                onValueChange = { actions.onRollChange(index, it) },
                label = "d${uiState.hitDieSize} roll",
                modifier = Modifier.weight(1f),
                numeric = true,
            )
            val healing = uiState.preview?.hitDieHealing?.getOrNull(index)
            Text(
                if (healing != null) "$roll ${signedSpaced(uiState.constitutionModifier)} = $healing" else "avg ${uiState.averageRoll}",
                style = LedgerText.smallNumber,
            )
            TextButton(onClick = { actions.removeRoll(index) }) { Text("Remove") }
        }
    }
    LedgerOutlinedButton(onClick = actions::spendHitDie, enabled = uiState.canSpendHitDie, modifier = Modifier.fillMaxWidth()) {
        Text("Spend a hit die (d${uiState.hitDieSize}) · ${uiState.hitDiceRemaining - uiState.rolls.size} left")
    }
}

@Composable
private fun RestPreview(preview: RestOutcome) {
    Column {
        SectionHeader("Recovers")
        restLines(preview).forEach {
            Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
        }
    }
}

private fun signedSpaced(value: Int): String = signed(value).let { "${it.first()} ${it.drop(1)}" }

fun restLines(preview: RestOutcome): List<String> = buildList {
    add("HP ${preview.hitPointsBefore} → ${preview.hitPointsAfter}")
    if (preview.hitDiceSpent > 0) add("Hit dice −${preview.hitDiceSpent}")
    if (preview.hitDiceRecovered > 0) add("Hit dice +${preview.hitDiceRecovered}")
    addAll(preview.featuresRecovered)
    preview.slotsRecovered.forEach { add("${ORDINALS.getOrElse(it - 1) { "${it}th" }}-level slots") }
    if (preview.exhaustionAfter != preview.exhaustionBefore) add("Exhaustion ${preview.exhaustionBefore} → ${preview.exhaustionAfter}")
    if (preview.combatEnded) add("Combat ends")
}
