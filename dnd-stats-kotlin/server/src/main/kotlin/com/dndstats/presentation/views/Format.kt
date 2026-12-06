package com.dndstats.presentation.views

private const val MINUS = "−"

internal fun signed(value: Int): String = if (value >= 0) "+$value" else "$MINUS${-value}"

internal fun damage(dice: String, bonus: Int): String = when {
    bonus > 0 -> "$dice + $bonus"
    bonus < 0 -> "$dice $MINUS ${-bonus}"
    else -> dice
}
