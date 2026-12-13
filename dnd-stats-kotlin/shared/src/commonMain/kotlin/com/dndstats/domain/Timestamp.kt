package com.dndstats.domain

import kotlin.jvm.JvmInline

@JvmInline
value class Timestamp(val epochMillis: Long) : Comparable<Timestamp> {
    override fun compareTo(other: Timestamp): Int = epochMillis.compareTo(other.epochMillis)
}
