package com.dndstats.usecases

actual val systemClock: Clock = Clock { System.currentTimeMillis() }
