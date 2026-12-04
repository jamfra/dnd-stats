package com.dndstats.presentation

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import kotlin.uuid.Uuid

suspend fun ApplicationCall.receiveUuid(paramName: String = "id", label: String = "character"): Uuid? {
    val raw = parameters[paramName]
    val uuid = raw?.let { runCatching { Uuid.parse(it) }.getOrNull() }
    if (uuid == null) {
        respond(HttpStatusCode.BadRequest, if (raw == null) "Missing $label id" else "Invalid $label id")
    }
    return uuid
}

fun ApplicationCall.acceptsHtml(): Boolean =
    request.acceptItems().any { it.value.contains("text/html") }

fun ApplicationCall.acceptsJson(): Boolean =
    request.acceptItems().any { it.value.equals("application/json", ignoreCase = true) }
