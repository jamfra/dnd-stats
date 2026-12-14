package com.dndstats.domain

import kotlin.jvm.JvmInline

@JvmInline
value class Species(val value: String) {
    init {
        require(value == value.trim() && value.length <= MAX_LENGTH) { "Invalid species: $value" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 50

        fun parse(raw: String): Species? = raw.trim().takeIf { it.length <= MAX_LENGTH }?.let(::Species)
    }
}
