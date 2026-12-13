package com.dndstats.domain

import kotlin.jvm.JvmInline

@JvmInline
value class AbilityScore(val value: Int) {
    init {
        require(value in RANGE) { "Ability score must be in $RANGE: $value" }
    }

    val modifier: Int get() = (value - BASE).floorDiv(2)

    operator fun plus(other: AbilityScore): AbilityScore = AbilityScore(minOf(value + other.value, RANGE.last))

    override fun toString(): String = value.toString()

    companion object {
        val RANGE = 1..30
        private const val BASE = 10

        fun parse(value: Int): AbilityScore? = if (value in RANGE) AbilityScore(value) else null
    }
}
