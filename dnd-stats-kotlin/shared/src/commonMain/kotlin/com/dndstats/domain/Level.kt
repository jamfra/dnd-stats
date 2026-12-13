package com.dndstats.domain

import kotlin.jvm.JvmInline

@JvmInline
value class Level(val value: Int) {
    init {
        require(value in RANGE) { "Level must be in $RANGE: $value" }
    }

    val proficiencyBonus: Int get() = (value - 1) / LEVELS_PER_PROFICIENCY_STEP + BASE_PROFICIENCY_BONUS

    override fun toString(): String = value.toString()

    companion object {
        val RANGE = 1..20
        private const val LEVELS_PER_PROFICIENCY_STEP = 4
        private const val BASE_PROFICIENCY_BONUS = 2

        fun parse(value: Int): Level? = if (value in RANGE) Level(value) else null
    }
}
