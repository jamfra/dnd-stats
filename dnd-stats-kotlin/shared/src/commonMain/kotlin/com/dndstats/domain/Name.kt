package com.dndstats.domain

import kotlin.jvm.JvmInline

sealed interface NameError : CharacterError, FeatureError, ItemError, WeaponError {
    data object Required : NameError

    data class TooLong(val max: Int) : NameError
}

@JvmInline
value class Name(val value: String) {
    init {
        require(value.isNotBlank() && value == value.trim() && value.length <= MAX_LENGTH) { "Invalid name: $value" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 50

        fun of(raw: String): Validated<Name, NameError> {
            val trimmed = raw.trim()
            return when {
                trimmed.isEmpty() -> Validated.Invalid(listOf(NameError.Required))
                trimmed.length > MAX_LENGTH -> Validated.Invalid(listOf(NameError.TooLong(MAX_LENGTH)))
                else -> Validated.Valid(Name(trimmed))
            }
        }
    }
}
