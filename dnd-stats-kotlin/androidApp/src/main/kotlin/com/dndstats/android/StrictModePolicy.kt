package com.dndstats.android

private const val APP_PACKAGE = "com.dndstats."

internal fun isAppViolation(violation: Throwable): Boolean =
    generateSequence(violation) { it.cause }
        .flatMap { it.stackTrace.asSequence() }
        .any { it.className.startsWith(APP_PACKAGE) }
