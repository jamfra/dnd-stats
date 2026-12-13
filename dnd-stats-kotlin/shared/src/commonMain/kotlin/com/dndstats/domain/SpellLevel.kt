package com.dndstats.domain

import kotlin.jvm.JvmInline

@JvmInline
value class SpellLevel(val value: Int) : Comparable<SpellLevel> {
    init {
        require(value in RANGE) { "Spell level must be in $RANGE: $value" }
    }

    override fun compareTo(other: SpellLevel): Int = value.compareTo(other.value)

    override fun toString(): String = value.toString()

    companion object {
        val RANGE = 1..9

        fun parse(value: Int): SpellLevel? = if (value in RANGE) SpellLevel(value) else null
    }
}
