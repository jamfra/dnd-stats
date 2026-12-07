package com.dndstats.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.theme.LedgerText

private val RULE = 2.dp

@Composable
fun Label(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text = text.uppercase(), style = LedgerText.label, color = color, modifier = modifier)
}

fun Modifier.ruleBelow(color: Color, thickness: Dp = RULE) = drawBehind {
    val y = size.height - thickness.toPx() / 2
    drawLine(color, Offset(0f, y), Offset(size.width, y), thickness.toPx())
}

fun Modifier.ruleAbove(color: Color, thickness: Dp = RULE) = drawBehind {
    val y = thickness.toPx() / 2
    drawLine(color, Offset(0f, y), Offset(size.width, y), thickness.toPx())
}

@Composable
fun Vital(label: String, value: String, modifier: Modifier = Modifier, below: @Composable ColumnScope.() -> Unit = {}) {
    Column(
        modifier = modifier
            .ruleBelow(MaterialTheme.colorScheme.onSurface)
            .padding(bottom = 6.dp),
    ) {
        Label(label)
        Text(value, style = LedgerText.bigNumber)
        below()
    }
}

@Composable
fun SectionHeader(label: String, modifier: Modifier = Modifier, aside: String? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .ruleAbove(MaterialTheme.colorScheme.onSurface)
            .padding(top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Label(label, color = MaterialTheme.colorScheme.onSurface)
        if (aside != null) Text(aside, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PreviewBar(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.onSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Label(label, color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.weight(1f, fill = false).padding(end = 12.dp))
        Text(value, style = LedgerText.number, color = MaterialTheme.colorScheme.surface)
    }
}

@Composable
fun RuleDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = RULE, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
fun LedgerRow(
    title: String,
    detail: String?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    showDivider: Boolean = true,
    footer: (@Composable () -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .rowClicks(onClick, onLongClick, onLongClickLabel)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (detail != null) {
                    Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                footer?.invoke()
            }
            trailing()
        }
        if (showDivider) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

private fun Modifier.rowClicks(onClick: (() -> Unit)?, onLongClick: (() -> Unit)?, onLongClickLabel: String?) =
    if (onClick == null && onLongClick == null) {
        this
    } else {
        combinedClickable(onLongClickLabel = onLongClickLabel, onLongClick = onLongClick, onClick = onClick ?: {})
    }

@Composable
fun <T> SegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val paper = MaterialTheme.colorScheme.surface
    Row(
        modifier = modifier
            .border(1.5.dp, ink)
            .selectableGroup(),
    ) {
        options.forEach { (value, text) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .background(if (isSelected) ink else paper)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(value) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(text, style = LedgerText.smallNumber, color = if (isSelected) paper else ink)
            }
        }
    }
}
