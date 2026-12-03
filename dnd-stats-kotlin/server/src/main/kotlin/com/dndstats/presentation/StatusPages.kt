package com.dndstats.presentation

import com.dndstats.usecases.CharacterNotFoundException
import com.dndstats.usecases.NotFoundException
import com.dndstats.usecases.WeaponNotFoundException
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.html.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import kotlinx.html.*

fun Application.configureStatusPages() {
    install(StatusPages) {
        exception<NotFoundException> { call, cause ->
            val title = when (cause) {
                is CharacterNotFoundException -> "Character not found"
                is WeaponNotFoundException -> "Weapon not found"
            }
            val message = cause.message ?: title
            if (call.acceptsHtml()) {
                call.respondHtml(HttpStatusCode.NotFound) {
                    body {
                        h1 { +title }
                        p { +message }
                        p {
                            a(href = "/") { +"Back to character list" }
                        }
                    }
                }
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to message))
            }
        }
        exception<Throwable> { call, cause ->
            call.application.environment.log.error("Unhandled error for ${call.request.local.uri}", cause)
            call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Internal server error"))
        }
    }
}
