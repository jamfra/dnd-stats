package com.dndstats.domain

import kotlin.jvm.JvmInline

@JvmInline
value class Feet(val value: Int) : Comparable<Feet> {
    init {
        require(isValid(value)) { "Feet must be a non-negative multiple of $STEP: $value" }
    }

    override fun compareTo(other: Feet): Int = value.compareTo(other.value)

    override fun toString(): String = value.toString()

    companion object {
        const val STEP = 5
        val ZERO = Feet(0)

        fun parse(value: Int): Feet? = if (isValid(value)) Feet(value) else null

        private fun isValid(value: Int) = value >= 0 && value % STEP == 0
    }
}
