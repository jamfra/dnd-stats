package com.dndstats.android.ui.charactersheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.FormTextField
import com.dndstats.android.ui.components.LedgerOutlinedButton
import com.dndstats.android.ui.components.LedgerRow
import com.dndstats.android.ui.components.SectionHeader
import com.dndstats.android.ui.components.ValidationErrors
import com.dndstats.usecases.play.ActiveConditions
import com.dndstats.usecases.play.Conditions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddConditionSheet(conditions: ActiveConditions, error: String?, actions: ConditionActions) {
    ModalBottomSheet(
        onDismissRequest = actions::closeAddSheet,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RectangleShape,
    ) {
        AddConditionContent(conditions, error, actions)
    }
}

@Composable
fun AddConditionContent(conditions: ActiveConditions, error: String?, actions: ConditionActions) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
            .imePadding()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Add condition", style = MaterialTheme.typography.titleLarge)
        error?.let { ValidationErrors(listOf(it)) }
        if (!conditions.concentrating) ConcentrationField(actions)
        if (conditions.exhaustionLevel == 0) {
            LedgerRow(title = "Exhaustion", detail = "Starts at level 1", onClick = actions::startExhaustion)
        }
        SectionHeader("Conditions")
        val available = Conditions.AVAILABLE - conditions.conditions.toSet()
        available.forEachIndexed { index, name ->
            LedgerRow(title = name, detail = null, onClick = { actions.add(name) }, showDivider = index < available.lastIndex)
        }
    }
}

@Composable
private fun ConcentrationField(actions: ConditionActions) {
    var label by rememberSaveable { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FormTextField(label, { label = it }, "Concentrating on (optional)", Modifier.weight(1f))
        LedgerOutlinedButton(onClick = { actions.startConcentrating(label) }) { Text("Start") }
    }
}
