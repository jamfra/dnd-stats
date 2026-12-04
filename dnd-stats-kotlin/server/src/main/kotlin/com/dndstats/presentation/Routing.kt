package com.dndstats.presentation

import io.ktor.server.application.*
import io.ktor.server.routing.*

fun Application.configureRouting(useCases: UseCases) {
    routing {
        characterRoutes(useCases)
        weaponRoutes(useCases)
    }
}
