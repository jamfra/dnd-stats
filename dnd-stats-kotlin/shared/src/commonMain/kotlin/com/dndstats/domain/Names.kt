package com.dndstats.domain

internal fun isValidName(name: String, maxLength: Int): Boolean =
    name.isNotBlank() && name == name.trim() && name.length <= maxLength

internal fun <E> nameErrors(trimmedName: String, maxLength: Int, required: E, tooLong: E): List<E> = when {
    trimmedName.isEmpty() -> listOf(required)
    trimmedName.length > maxLength -> listOf(tooLong)
    else -> emptyList()
}
