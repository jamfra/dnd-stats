package com.dndstats.presentation

import io.ktor.server.application.*
import io.ktor.server.http.content.*
import io.ktor.server.routing.*

fun Application.configureRouting(useCases: UseCases) {
    routing {
        staticResources("/static", "static")
        characterRoutes(useCases)
        weaponRoutes(useCases)
    }
}
