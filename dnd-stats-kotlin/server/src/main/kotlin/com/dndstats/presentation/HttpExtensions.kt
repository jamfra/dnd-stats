package com.dndstats.presentation

import com.dndstats.presentation.views.page
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.html.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import kotlinx.html.*
import kotlin.uuid.Uuid

suspend fun ApplicationCall.receiveUuid(paramName: String = "id", label: String = "character"): Uuid? {
    val raw = parameters[paramName]
    val uuid = raw?.let { runCatching { Uuid.parse(it) }.getOrNull() }
    if (uuid == null) {
        respond(HttpStatusCode.BadRequest, if (raw == null) "Missing $label id" else "Invalid $label id")
    }
    return uuid
}

fun ApplicationCall.wantsJson(): Boolean {
    val accepted = request.acceptItems()
    val json = accepted.firstOrNull { it.value.equals("application/json", ignoreCase = true) } ?: return false
    val html = accepted.firstOrNull { it.value.equals("text/html", ignoreCase = true) }
    return html == null || json.quality > html.quality
}

suspend fun ApplicationCall.respondCharacterNotFound(id: Uuid) = respondNotFound(
    "Character not found",
    "No character with id: $id"
)

suspend fun ApplicationCall.respondWeaponNotFound(id: Uuid) = respondNotFound(
    "Weapon not found",
    "No weapon with id: $id"
)

suspend fun ApplicationCall.respondValidationErrors(messages: List<String>, page: HTML.() -> Unit) {
    if (wantsJson()) {
        respond(HttpStatusCode.BadRequest, mapOf("errors" to messages))
    } else {
        respondHtml(HttpStatusCode.BadRequest, page)
    }
}

private suspend fun ApplicationCall.respondNotFound(title: String, message: String) {
    if (wantsJson()) {
        respond(HttpStatusCode.NotFound, mapOf("error" to message))
    } else {
        respondHtml(HttpStatusCode.NotFound) {
            page(title) {
                h1 { +title }
                p { +message }
                p {
                    a(href = "/") { +"Back to character list" }
                }
            }
        }
    }
}
