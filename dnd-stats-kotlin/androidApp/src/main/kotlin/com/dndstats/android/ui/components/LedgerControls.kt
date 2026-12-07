package com.dndstats.android.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

private val OUTLINE = 2.dp
private val TOGGLE_BORDER = 1.5.dp
private val TOGGLE_WIDTH = 44.dp
private val TOGGLE_HEIGHT = 24.dp
private val THUMB_SIZE = 16.dp
private val THUMB_INSET = 2.5.dp

@Composable
fun LedgerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Button(onClick = onClick, modifier = modifier, enabled = enabled, shape = RectangleShape, content = content)
}

@Composable
fun LedgerOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RectangleShape,
        border = BorderStroke(OUTLINE, MaterialTheme.colorScheme.onSurface),
        content = content,
    )
}

@Composable
fun LedgerToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val paper = MaterialTheme.colorScheme.surface
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) TOGGLE_WIDTH - THUMB_SIZE - THUMB_INSET * 2 else 0.dp,
        label = "thumb",
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(TOGGLE_WIDTH, TOGGLE_HEIGHT)
                .background(if (checked) ink else paper)
                .border(TOGGLE_BORDER, ink)
                .padding(THUMB_INSET),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(THUMB_SIZE)
                    .background(if (checked) paper else ink),
            )
        }
    }
}
