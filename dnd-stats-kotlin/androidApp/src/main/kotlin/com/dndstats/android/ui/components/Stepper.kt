package com.dndstats.android.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.theme.LedgerText

private val STEP_BUTTON_SIZE = 40.dp

@Composable
fun Stepper(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    canDecrement: Boolean = true,
    canIncrement: Boolean = true,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    Column(modifier = modifier.ruleBelow(ink, 1.5.dp).padding(top = 8.dp)) {
        Label(label)
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton("−", "Decrease $label", onDecrement, canDecrement)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f).semantics { contentDescription = label },
                singleLine = true,
                textStyle = LedgerText.number.copy(color = ink, textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                cursorBrush = SolidColor(ink),
            )
            StepButton("+", "Increase $label", onIncrement, canIncrement)
        }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit, enabled: Boolean) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(STEP_BUTTON_SIZE).semantics { contentDescription = description },
    ) {
        Text(symbol, style = LedgerText.number, modifier = Modifier.clearAndSetSemantics {})
    }
}
