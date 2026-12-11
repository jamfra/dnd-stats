package com.dndstats.gateways

internal expect fun <R> locked(lock: Any, block: () -> R): R
