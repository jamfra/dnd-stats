package com.dndstats.gateways

internal actual fun <R> locked(lock: Any, block: () -> R): R = synchronized(lock, block)
