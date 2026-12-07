package com.dndstats.domain

sealed interface ConcentrationError {
    data class LabelTooLong(val max: Int) : ConcentrationError
}

data class Concentration(val label: String? = null) {
    init {
        require(label == null || (label.isNotBlank() && label == label.trim() && label.length <= MAX_LABEL_LENGTH)) {
            "Invalid concentration label: $label"
        }
    }

    companion object {
        const val MAX_LABEL_LENGTH = 60

        fun of(label: String?): Validated<Concentration, ConcentrationError> {
            val trimmed = label?.trim()?.takeIf { it.isNotEmpty() }
            return if (trimmed != null && trimmed.length > MAX_LABEL_LENGTH) {
                Validated.Invalid(listOf(ConcentrationError.LabelTooLong(MAX_LABEL_LENGTH)))
            } else {
                Validated.Valid(Concentration(trimmed))
            }
        }
    }
}
