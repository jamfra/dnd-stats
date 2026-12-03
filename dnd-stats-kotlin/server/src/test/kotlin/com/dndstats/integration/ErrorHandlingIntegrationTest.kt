package com.dndstats.integration

import com.dndstats.buildUseCases
import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.presentation.configureRouting
import com.dndstats.presentation.configureSerialization
import com.dndstats.presentation.configureStatusPages
import com.dndstats.usecases.CharacterStore
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class ErrorHandlingIntegrationTest {

    private fun withApp(store: CharacterStore = InMemoryCharacterStore(), block: suspend ApplicationTestBuilder.() -> Unit) =
        testApplication {
            application {
                configureSerialization()
                configureStatusPages()
                configureRouting(buildUseCases(store))
            }
            block()
        }

    private fun failingStore(error: Throwable): CharacterStore = object : CharacterStore by InMemoryCharacterStore() {
        override fun getAll() = throw error
    }

    @Test
    fun `missing character returns 404 json error`() = withApp {
        val id = Uuid.random()

        val response = client.get("/character/$id") { accept(ContentType.Application.Json) }

        assertEquals(HttpStatusCode.NotFound, response.status)
        assertTrue(response.bodyAsText().contains("No character with id: $id"))
    }

    @Test
    fun `unexpected NoSuchElementException returns 500 rather than 404`() =
        withApp(failingStore(NoSuchElementException("List is empty."))) {
            val response = client.get("/") { accept(ContentType.Application.Json) }

            assertEquals(HttpStatusCode.InternalServerError, response.status)
            assertFalse(response.bodyAsText().contains("List is empty."))
        }

    @Test
    fun `unexpected IllegalArgumentException returns 500 without leaking its message`() =
        withApp(failingStore(IllegalArgumentException("internal detail"))) {
            val response = client.get("/") { accept(ContentType.Application.Json) }

            assertEquals(HttpStatusCode.InternalServerError, response.status)
            assertFalse(response.bodyAsText().contains("internal detail"))
        }
}
