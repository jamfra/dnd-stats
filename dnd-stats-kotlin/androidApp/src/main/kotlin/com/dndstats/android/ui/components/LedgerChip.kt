package com.dndstats.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CHIP_HEIGHT = 32.dp
private val SMALL_CHIP_HEIGHT = 22.dp
private val CHIP_BORDER = 1.5.dp
private val DASH = floatArrayOf(10f, 6f)

@Composable
fun LedgerChip(
    text: String,
    modifier: Modifier = Modifier,
    style: ChipStyle = ChipStyle.SOLID,
    small: Boolean = false,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    onRemove: (() -> Unit)? = null,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val content = when (style) {
        ChipStyle.SOLID -> MaterialTheme.colorScheme.surface
        ChipStyle.OUTLINE -> ink
        ChipStyle.DASHED -> muted
    }
    Row(
        modifier = modifier
            .height(if (small) SMALL_CHIP_HEIGHT else CHIP_HEIGHT)
            .chipFrame(style, ink, muted),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = TextStyle(fontSize = if (small) 10.sp else 12.sp, fontWeight = FontWeight.SemiBold),
            color = content,
            modifier = Modifier
                .let { if (onClick != null) it.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick) else it }
                .padding(horizontal = if (small) 6.dp else 10.dp, vertical = 4.dp),
        )
        if (onRemove != null) {
            Box(
                modifier = Modifier
                    .size(CHIP_HEIGHT)
                    .clickable(role = Role.Button, onClick = onRemove)
                    .semantics { contentDescription = "Remove $text" },
                contentAlignment = Alignment.Center,
            ) {
                Text("×", color = content, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
            }
        }
    }
}

private fun Modifier.chipFrame(style: ChipStyle, ink: Color, muted: Color): Modifier = when (style) {
    ChipStyle.SOLID -> background(ink).border(CHIP_BORDER, ink)
    ChipStyle.OUTLINE -> border(CHIP_BORDER, ink)
    ChipStyle.DASHED -> drawBehind {
        drawRect(color = muted, style = Stroke(width = CHIP_BORDER.toPx(), pathEffect = PathEffect.dashPathEffect(DASH)))
    }
}
