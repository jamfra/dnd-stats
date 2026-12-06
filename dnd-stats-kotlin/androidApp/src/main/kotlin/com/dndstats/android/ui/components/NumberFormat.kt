package com.dndstats.android.ui.components

private const val MINUS = "−"

fun signed(value: Int): String = if (value >= 0) "+$value" else "$MINUS${-value}"

fun damage(dice: String, bonus: Int): String = when {
    bonus > 0 -> "$dice + $bonus"
    bonus < 0 -> "$dice $MINUS ${-bonus}"
    else -> dice
}
