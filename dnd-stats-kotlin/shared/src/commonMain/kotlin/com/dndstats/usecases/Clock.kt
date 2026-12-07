package com.dndstats.usecases

fun interface Clock {
    fun now(): Long
}

expect val systemClock: Clock
