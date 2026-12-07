package com.dndstats.integration

import com.dndstats.buildUseCases
import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.presentation.configureRouting
import com.dndstats.presentation.configureSerialization
import com.dndstats.presentation.configureStatusPages
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jsoup.Jsoup
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpeedIntegrationTest {

    private val aria = "name=Aria&species=Human&characterClass=Paladin&level=1&strength=15&dexterity=8&constitution=13" +
        "&intelligence=10&wisdom=12&charisma=14"

    private fun withApp(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        application {
            configureSerialization()
            configureStatusPages()
            configureRouting(buildUseCases(InMemoryCharacterStore()))
        }
        block()
    }

    private suspend fun HttpClient.postForm(path: String, body: String, accept: String = "text/html") = post(path) {
        contentType(ContentType.Application.FormUrlEncoded)
        header(HttpHeaders.Accept, accept)
        setBody(body)
    }

    private suspend fun HttpClient.create(body: String): String =
        postForm("/createCharacter", body).headers[HttpHeaders.Location]!!.removePrefix("/character/")

    private suspend fun HttpClient.speedOf(id: String): Int {
        val json = get("/character/$id") { header(HttpHeaders.Accept, "application/json") }.bodyAsText()
        return Json.parseToJsonElement(json).jsonObject.getValue("speed").jsonPrimitive.int
    }

    @Test
    fun `speed defaults to 30 and is part of the JSON sheet`() = withApp {
        assertEquals(30, client.speedOf(client.create(aria)))
        assertEquals(25, client.speedOf(client.create("$aria&speed=25")))
    }

    @Test
    fun `the edit form shows the saved speed and keeps it`() = withApp {
        val id = client.create("$aria&speed=25")

        val form = Jsoup.parse(client.get("/character/$id/edit") { header(HttpHeaders.Accept, "text/html") }.bodyAsText())
        val field = form.selectFirst("input[name=speed]")!!
        assertEquals("25", field.attr("value"))
        assertEquals("5", field.attr("step"))

        client.postForm("/character/$id/edit", "$aria&speed=${field.attr("value")}")
        assertEquals(25, client.speedOf(id))
    }

    @Test
    fun `an invalid speed is rejected with a message`() = withApp {
        val response = client.postForm("/createCharacter", "$aria&speed=33")

        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertTrue(response.bodyAsText().contains("Speed must be a multiple of 5 between 0 and 120"))

        val json = client.postForm("/createCharacter", "$aria&speed=abc", accept = "application/json")
        assertEquals(HttpStatusCode.BadRequest, json.status)
        assertTrue(json.bodyAsText().contains("Speed must be a multiple of 5 between 0 and 120"))
    }
}
