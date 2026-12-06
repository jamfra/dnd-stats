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
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class EditCharacterIntegrationTest {

    private fun withApp(
        store: InMemoryCharacterStore = InMemoryCharacterStore(),
        block: suspend ApplicationTestBuilder.(store: InMemoryCharacterStore) -> Unit,
    ) = testApplication {
        application {
            val useCases = buildUseCases(store)
            configureSerialization()
            configureStatusPages()
            configureRouting(useCases)
        }
        block(store)
    }

    private suspend fun createCharacter(client: HttpClient): String {
        val response = client.post("/createCharacter") {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(
                "name=Aria&species=Human&characterClass=Paladin&level=1&strength=15&dexterity=8&constitution=13&intelligence=10&wisdom=12&charisma=14"
            )
        }
        assertEquals(HttpStatusCode.Found, response.status)
        val location = response.headers[HttpHeaders.Location]
            ?: fail("Missing redirect location header")
        return location.removePrefix("/character/")
    }

    @Test
    fun `character sheet includes an edit link pointing to character edit form`() = withApp {
        val characterId = createCharacter(client)

        val response = client.get("/character/$characterId") {
            header(HttpHeaders.Accept, "text/html")
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val html = response.bodyAsText()

        assertTrue(
            html.contains("href=\"/character/$characterId/edit\""),
            "Expected link to edit character form at /character/$characterId/edit",
        )
    }

    @Test
    fun `GET character edit responds with edit form containing pre-populated fields and armour class override`() = withApp {
        val characterId = createCharacter(client)

        val response = client.get("/character/$characterId/edit")
        assertEquals(HttpStatusCode.OK, response.status)
        val html = response.bodyAsText()

        assertTrue(html.contains("Edit Character"), "Expected heading 'Edit Character'")
        assertTrue(html.contains("value=\"Aria\""), "Expected pre-populated name 'Aria'")
        assertTrue(html.contains("value=\"Human\""), "Expected pre-populated species 'Human'")
        assertTrue(html.contains("Paladin"), "Expected Paladin class selected or present")
        assertTrue(html.contains("value=\"1\""), "Expected pre-populated level '1'")
        assertTrue(html.contains("value=\"15\""), "Expected pre-populated strength '15'")
        assertTrue(html.contains("value=\"8\""), "Expected pre-populated dexterity '8'")
        assertTrue(
            html.contains("name=\"armourClassOverride\"") || html.contains("name=\"armourClassOverride\""),
            "Expected armour class override field"
        )
    }

    @Test
    fun `POST character edit updates character details and redirects to sheet with recalculated values`() = withApp {
        val characterId = createCharacter(client)

        val editResponse = client.post("/character/$characterId/edit") {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(
                "name=Aria+the+Valiant&species=Elf&characterClass=Paladin&level=5&strength=16&dexterity=14&constitution=14&intelligence=10&wisdom=12&charisma=16"
            )
        }
        assertEquals(HttpStatusCode.Found, editResponse.status)
        assertEquals("/character/$characterId", editResponse.headers[HttpHeaders.Location])

        val sheetResponse = client.get("/character/$characterId") {
            header(HttpHeaders.Accept, "text/html")
        }
        assertEquals(HttpStatusCode.OK, sheetResponse.status)
        val html = sheetResponse.bodyAsText()

        val sheet = SheetPage(html)
        assertEquals("Aria the Valiant", sheet.heading, "Expected updated name")
        assertEquals("Elf Paladin · Level 5", sheet.subtitle, "Expected updated species and level")
        assertEquals("+3", sheet.vital("proficiency"), "Expected recalculated proficiency bonus +3 for level 5")
        assertEquals("44", sheet.vital("hit-points"), "Expected recalculated hitpoints (10 + 2 at level 1, then 4 levels of 6 + 2 = 44)")
        assertEquals("12", sheet.vital("armour-class"), "Expected recalculated armour class (10 + dex mod +2 = 12)")
        assertEquals("14", sheet.ability("dexterity")?.score, "Expected updated dexterity score")
        assertEquals("+2", sheet.ability("dexterity")?.modifier, "Expected updated dexterity modifier")
    }

    @Test
    fun `POST character edit with armour class override replaces calculated armour class`() = withApp {
        val characterId = createCharacter(client)

        val editResponse = client.post("/character/$characterId/edit") {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(
                "name=Aria&species=Human&characterClass=Paladin&level=1&strength=15&dexterity=8&constitution=13&intelligence=10&wisdom=12&charisma=14&armourClassOverride=18"
            )
        }
        assertEquals(HttpStatusCode.Found, editResponse.status)
        assertEquals("/character/$characterId", editResponse.headers[HttpHeaders.Location])

        val sheetResponse = client.get("/character/$characterId") {
            header(HttpHeaders.Accept, "text/html")
        }
        assertEquals(HttpStatusCode.OK, sheetResponse.status)
        val html = sheetResponse.bodyAsText()

        assertEquals("18", SheetPage(html).vital("armour-class"), "Expected overridden armour class 18")
    }

    @Test
    fun `POST character edit with invalid inputs returns bad request naming fields at fault`() = withApp {
        val characterId = createCharacter(client)

        val editResponse = client.post("/character/$characterId/edit") {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(
                "name=&species=Human&characterClass=&level=25&strength=0&dexterity=8&constitution=13&intelligence=10&wisdom=12&charisma=14&armourClassOverride=35"
            )
        }
        assertEquals(HttpStatusCode.BadRequest, editResponse.status)
        val body = editResponse.bodyAsText()

        assertTrue(body.contains("Name"), "Expected error mentioning Name")
        assertTrue(body.contains("Class"), "Expected error mentioning Class")
        assertTrue(body.contains("Level"), "Expected error mentioning Level")
        assertTrue(body.contains("Strength"), "Expected error mentioning Strength")
        assertTrue(
            body.contains("Armour class") || body.contains("Armour class"),
            "Expected error mentioning Armour class override"
        )
    }

    @Test
    fun `POST character edit with invalid inputs keeps the submitted values in the form`() = withApp {
        val id = createCharacter(client)

        val response = client.post("/character/$id/edit") {
            contentType(ContentType.Application.FormUrlEncoded)
            header(HttpHeaders.Accept, "text/html")
            setBody(
                "name=Aria+Renamed&species=Elf&characterClass=Bard&level=25&strength=17&dexterity=8&constitution=13&intelligence=10&wisdom=12&charisma=14&armourClassOverride=16"
            )
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
        val html = response.bodyAsText()
        assertTrue(html.contains("value=\"Aria Renamed\""), html)
        assertTrue(html.contains("value=\"Elf\""), html)
        assertTrue(Regex("""<option value="Bard" selected""").containsMatchIn(html), html)
        assertTrue(html.contains("value=\"25\""), html)
        assertTrue(html.contains("value=\"17\""), html)
        assertTrue(html.contains("value=\"16\""), html)
    }
}
