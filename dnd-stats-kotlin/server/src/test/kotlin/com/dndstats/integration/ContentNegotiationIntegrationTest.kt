package com.dndstats.integration

import com.dndstats.buildUseCases
import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.presentation.configureRouting
import com.dndstats.presentation.configureSerialization
import com.dndstats.presentation.configureStatusPages
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.character.CreateCharacter
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.server.testing.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class ContentNegotiationIntegrationTest {

    private val store = InMemoryCharacterStore()
    private val characterId = (
        CreateCharacter(store).execute(
            CreateCharacter.Input(
                CharacterInput("Aria", "Elf", ClassOption.PALADIN, 1, CharacterInput.AbilityScoreInput(15, 13, 14, 10, 12, 8)),
            ),
        ) as CreateCharacter.Output.Created
        ).id

    private fun withApp(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        application {
            configureSerialization()
            configureStatusPages()
            configureRouting(buildUseCases(store))
        }
        block()
    }

    private val paths get() = listOf("/", "/character/$characterId", "/character/${Uuid.random()}")

    private fun io.ktor.client.statement.HttpResponse.isHtml() = contentType()?.match(ContentType.Text.Html) == true

    private fun io.ktor.client.statement.HttpResponse.isJson() = contentType()?.match(ContentType.Application.Json) == true

    @Test
    fun `routes answer with HTML when no Accept header is sent`() = withApp {
        paths.forEach { path -> assertTrue(client.get(path).isHtml(), path) }
    }

    @Test
    fun `routes answer with HTML for a wildcard Accept header`() = withApp {
        paths.forEach { path -> assertTrue(client.get(path) { header(HttpHeaders.Accept, "*/*") }.isHtml(), path) }
    }

    @Test
    fun `routes answer with JSON when it is asked for`() = withApp {
        paths.forEach { path -> assertTrue(client.get(path) { accept(ContentType.Application.Json) }.isJson(), path) }
    }

    @Test
    fun `HTML wins when the browser prefers it over JSON`() = withApp {
        val response = client.get("/character/$characterId") { header(HttpHeaders.Accept, "text/html, application/json;q=0.9") }

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.isHtml())
    }
}
