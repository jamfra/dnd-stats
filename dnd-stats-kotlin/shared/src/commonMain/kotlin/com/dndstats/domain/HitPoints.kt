package com.dndstats.domain

import kotlin.jvm.JvmInline

@JvmInline
value class HitPoints(val value: Int) : Comparable<HitPoints> {
    init {
        require(value >= 0) { "Hit points must not be negative: $value" }
    }

    operator fun plus(other: HitPoints): HitPoints = HitPoints(value + other.value)

    operator fun plus(amount: HitPointAmount): HitPoints = HitPoints(value + amount.value)

    operator fun minus(other: HitPoints): HitPoints = HitPoints((value - other.value).coerceAtLeast(0))

    operator fun minus(amount: HitPointAmount): HitPoints = HitPoints((value - amount.value).coerceAtLeast(0))

    override fun compareTo(other: HitPoints): Int = value.compareTo(other.value)

    override fun toString(): String = value.toString()

    companion object {
        val ZERO = HitPoints(0)
    }
}
