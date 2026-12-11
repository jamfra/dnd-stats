package com.dndstats.android.ui.charactersheet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.Stepper
import com.dndstats.android.ui.theme.LedgerText
import com.dndstats.usecases.combat.CombatState
import com.dndstats.usecases.combat.Slot

private const val MOVE_STEP = 5
private val STRIP_BORDER = 2.dp

private val SLOT_LABELS = listOf(Slot.ACTION to "Action", Slot.BONUS_ACTION to "Bonus", Slot.REACTION to "Reaction")

@Composable
fun TurnStrip(combat: CombatState, speed: Int, actions: CombatActions, modifier: Modifier = Modifier) {
    var editingMove by remember { mutableStateOf(false) }
    val ink = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .border(STRIP_BORDER, ink),
    ) {
        SLOT_LABELS.forEach { (slot, label) ->
            val used = combat.isUsed(slot)
            StripCell(
                title = label,
                detail = if (used) "used" else "free",
                inverted = used,
                modifier = Modifier
                    .weight(1f)
                    .toggleable(value = used, role = Role.Switch) { actions.setSlot(slot, it) },
            )
        }
        StripCell(
            title = "Move",
            detail = "${combat.feetMoved}/$speed ft",
            inverted = false,
            modifier = Modifier
                .weight(1f)
                .clickable(onClickLabel = "Change movement", role = Role.Button) { editingMove = true },
        )
    }
    if (editingMove) MovementDialog(combat.feetMoved, speed, actions) { editingMove = false }
}

@Composable
private fun StripCell(title: String, detail: String, inverted: Boolean, modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val paper = MaterialTheme.colorScheme.surface
    val content = if (inverted) paper else ink
    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(if (inverted) ink else paper)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            title,
            color = content,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                textDecoration = if (inverted) TextDecoration.LineThrough else null,
            ),
        )
        Text(detail, color = content, style = LedgerText.label)
    }
}

@Composable
private fun MovementDialog(feet: Int, speed: Int, actions: CombatActions, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Movement") },
        text = {
            Stepper(
                label = "Feet moved",
                value = "$feet",
                onValueChange = {},
                onDecrement = { actions.setMovement(feet - MOVE_STEP) },
                onIncrement = { actions.setMovement(feet + MOVE_STEP) },
                canDecrement = feet > 0,
                canIncrement = feet + MOVE_STEP <= speed,
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}
