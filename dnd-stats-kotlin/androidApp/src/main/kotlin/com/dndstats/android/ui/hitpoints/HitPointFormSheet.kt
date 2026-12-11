package com.dndstats.android.ui.hitpoints

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.FormTextField
import com.dndstats.android.ui.components.LedgerButton
import com.dndstats.android.ui.components.PreviewBar
import com.dndstats.android.ui.components.SegmentedControl
import com.dndstats.android.ui.components.ValidationErrors
import com.dndstats.usecases.play.HitPointChange

private val HEAL_OPTIONS = listOf(HitPointChange.HEALING to "Heal", HitPointChange.TEMPORARY_HIT_POINTS to "Temp HP")

interface HitPointFormActions {
    fun onAmountChange(value: String)
    fun onChangeTypeChange(change: HitPointChange)
    fun apply()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HitPointFormSheet(viewModel: HitPointFormViewModel, onDismiss: () -> Unit, onApplied: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.applied) {
        if (uiState.applied) onApplied()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RectangleShape,
    ) {
        HitPointFormContent(uiState, viewModel)
    }
}

@Composable
fun HitPointFormContent(uiState: HitPointFormUiState, actions: HitPointFormActions) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
            .imePadding()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val title = when {
            uiState.itemName != null -> "Use ${uiState.itemName}"
            uiState.isDamage -> "Take damage"
            else -> "Heal"
        }
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (!uiState.isDamage && uiState.itemName == null) {
            SegmentedControl(HEAL_OPTIONS, uiState.change, actions::onChangeTypeChange, Modifier.fillMaxWidth())
        }
        Column {
            FormTextField(
                uiState.amount,
                actions::onAmountChange,
                if (uiState.itemName != null) "Amount healed" else "Amount",
                numeric = true
            )
            ValidationErrors(uiState.validationErrors)
        }
        uiState.preview?.let { PreviewBar(label = "Hit points", value = it) }
        LedgerButton(onClick = actions::apply, enabled = !uiState.isSubmitting, modifier = Modifier.fillMaxWidth()) {
            Text("Apply")
        }
    }
}
