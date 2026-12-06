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
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class WeaponsIntegrationTest {

    private val longsword = "name=Longsword&diceCount=1&dieSize=8&damageType=slashing&ability=Strength&magicBonus=1&proficient=true"

    private fun withApp(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        application {
            configureSerialization()
            configureStatusPages()
            configureRouting(buildUseCases(InMemoryCharacterStore()))
        }
        block()
    }

    private suspend fun createCharacter(client: HttpClient): String {
        val response = client.post("/createCharacter") {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(
                "name=Aria&species=Human&characterClass=Paladin&level=1&strength=15&dexterity=8&constitution=13&intelligence=10&wisdom=12&charisma=14"
            )
        }
        return response.headers[HttpHeaders.Location]!!.removePrefix("/character/")
    }

    private suspend fun HttpClient.postForm(path: String, body: String, accept: String = "text/html") = post(path) {
        contentType(ContentType.Application.FormUrlEncoded)
        header(HttpHeaders.Accept, accept)
        setBody(body)
    }

    private suspend fun HttpClient.sheetJson(characterId: String) =
        Json.parseToJsonElement(
            get("/character/$characterId") { header(HttpHeaders.Accept, "application/json") }.bodyAsText()
        ).jsonObject

    private suspend fun HttpClient.sheetHtml(characterId: String) =
        get("/character/$characterId") { header(HttpHeaders.Accept, "text/html") }.bodyAsText()

    @Test
    fun `sheet links to the add weapon form`() = withApp {
        val id = createCharacter(client)

        val html = client.sheetHtml(id)

        assertTrue(html.contains("href=\"/character/$id/weapons/new\""))
        assertTrue(SheetPage(html).text.contains("No weapons yet"), html)
    }

    @Test
    fun `add weapon form shows every field option`() = withApp {
        val id = createCharacter(client)

        val html = client.get("/character/$id/weapons/new").bodyAsText()

        listOf(
            "name=\"name\"",
            "name=\"diceCount\"",
            "name=\"dieSize\"",
            "name=\"damageType\"",
            "name=\"ability\"",
            "name=\"magicBonus\"",
            "name=\"proficient\""
        )
            .forEach { assertTrue(html.contains(it), "Missing field $it") }
        listOf("acid", "bludgeoning", "cold", "fire", "force", "lightning", "necrotic", "piercing", "poison", "psychic", "radiant", "slashing", "thunder")
            .forEach { assertTrue(html.contains("value=\"$it\""), "Missing damage type $it") }
        listOf(4, 6, 8, 10, 12, 20).forEach { assertTrue(html.contains("value=\"$it\""), "Missing die size $it") }
    }

    @Test
    fun `adding weapons shows them on the sheet in order`() = withApp {
        val id = createCharacter(client)

        val response = client.postForm("/character/$id/weapons/new", longsword)
        assertEquals(HttpStatusCode.Found, response.status)
        assertEquals("/character/$id", response.headers[HttpHeaders.Location])
        client.postForm(
            "/character/$id/weapons/new",
            "name=Shortbow&diceCount=1&dieSize=6&damageType=piercing&ability=Dexterity&magicBonus=0"
        )

        val weapons = client.sheetJson(id)["weapons"]!!.jsonArray
        assertEquals(listOf("Longsword", "Shortbow"), weapons.map { it.jsonObject["name"]!!.jsonPrimitive.content })
        val sword = weapons[0].jsonObject
        assertEquals("1d8", sword["damageDice"]!!.jsonPrimitive.content)
        assertEquals("slashing", sword["damageType"]!!.jsonPrimitive.content)
        assertEquals("Strength", sword["ability"]!!.jsonPrimitive.content)
        assertEquals(1, sword["magicBonus"]!!.jsonPrimitive.int)
        assertTrue(sword["proficient"]!!.jsonPrimitive.boolean)
        assertFalse(weapons[1].jsonObject["proficient"]!!.jsonPrimitive.boolean)

        val sheet = SheetPage(client.sheetHtml(id))
        val swordId = sword["id"]!!.jsonPrimitive.content
        val bowId = weapons[1].jsonObject["id"]!!.jsonPrimitive.content
        assertEquals(
            SheetPage.WeaponRow("Longsword", "1d8 slashing · Strength · +1 magic", "+5", "1d8 + 3 slashing", equipped = false),
            sheet.weapon(swordId),
        )
        assertEquals(
            SheetPage.WeaponRow("Shortbow", "1d6 piercing · Dexterity · not proficient", "−1", "1d6 − 1 piercing", equipped = false),
            sheet.weapon(bowId),
        )
    }

    @Test
    fun `invalid weapon re-renders the form with errors and keeps input`() = withApp {
        val id = createCharacter(client)

        val response = client.postForm(
            "/character/$id/weapons/new",
            "name=Club&diceCount=11&dieSize=7&damageType=sonic&ability=Wisdom&magicBonus=4"
        )

        assertEquals(HttpStatusCode.BadRequest, response.status)
        val html = response.bodyAsText()
        assertTrue(html.contains("Number of damage dice must be between 1 and 10"))
        assertTrue(html.contains("Die size must be one of"))
        assertTrue(html.contains("Damage type must be one of the 13 damage types"))
        assertTrue(html.contains("Ability must be Strength or Dexterity"))
        assertTrue(html.contains("Magic bonus must be between 0 and 3"))
        assertTrue(html.contains("value=\"Club\""))
        assertTrue(client.sheetJson(id)["weapons"]!!.jsonArray.isEmpty())
    }

    @Test
    fun `invalid weapon returns JSON errors when requested`() = withApp {
        val id = createCharacter(client)

        val response = client.postForm("/character/$id/weapons/new", "name=", accept = "application/json")

        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertTrue(response.bodyAsText().contains("Weapon name is required"))
    }

    @Test
    fun `editing a weapon pre-fills the form and saves changes`() = withApp {
        val id = createCharacter(client)
        client.postForm("/character/$id/weapons/new", longsword)
        val weaponId = client.sheetJson(id)["weapons"]!!.jsonArray[0].jsonObject["id"]!!.jsonPrimitive.content

        val form = client.get("/character/$id/weapons/$weaponId/edit").bodyAsText()
        assertTrue(form.contains("value=\"Longsword\""))
        assertTrue(form.contains("action=\"/character/$id/weapons/$weaponId/edit\""))

        val response = client.postForm(
            "/character/$id/weapons/$weaponId/edit",
            "name=Greatsword&diceCount=2&dieSize=6&damageType=slashing&ability=Strength&magicBonus=0",
        )
        assertEquals(HttpStatusCode.Found, response.status)

        val weapon = client.sheetJson(id)["weapons"]!!.jsonArray.single().jsonObject
        assertEquals(weaponId, weapon["id"]!!.jsonPrimitive.content)
        assertEquals("Greatsword", weapon["name"]!!.jsonPrimitive.content)
        assertEquals("2d6", weapon["damageDice"]!!.jsonPrimitive.content)
        assertFalse(weapon["proficient"]!!.jsonPrimitive.boolean)
    }

    @Test
    fun `deleting a weapon removes it from the sheet`() = withApp {
        val id = createCharacter(client)
        client.postForm("/character/$id/weapons/new", longsword)
        val weaponId = client.sheetJson(id)["weapons"]!!.jsonArray[0].jsonObject["id"]!!.jsonPrimitive.content
        assertTrue(client.sheetHtml(id).contains("action=\"/character/$id/weapons/$weaponId/delete\""))

        val response = client.postForm("/character/$id/weapons/$weaponId/delete", "")

        assertEquals(HttpStatusCode.Found, response.status)
        assertTrue(client.sheetJson(id)["weapons"]!!.jsonArray.isEmpty())
    }

    @Test
    fun `editing the character keeps its weapons`() = withApp {
        val id = createCharacter(client)
        client.postForm("/character/$id/weapons/new", longsword)

        client.postForm(
            "/character/$id/edit",
            "name=Aria&species=Human&characterClass=Paladin&level=5&strength=16&dexterity=8&constitution=13&intelligence=10&wisdom=12&charisma=14",
        )

        assertEquals(1, client.sheetJson(id)["weapons"]!!.jsonArray.size)
    }

    @Test
    fun `unknown weapon shows weapon not found`() = withApp {
        val id = createCharacter(client)
        val missing = Uuid.random()

        val edit = client.get("/character/$id/weapons/$missing/edit") { header(HttpHeaders.Accept, "text/html") }
        assertEquals(HttpStatusCode.NotFound, edit.status)
        assertTrue(edit.bodyAsText().contains("Weapon not found"))

        val delete = client.postForm("/character/$id/weapons/$missing/delete", "")
        assertEquals(HttpStatusCode.NotFound, delete.status)
    }

    @Test
    fun `invalid weapon id is a bad request`() = withApp {
        val id = createCharacter(client)

        val response = client.get("/character/$id/weapons/not-a-uuid/edit")

        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertTrue(response.bodyAsText().contains("Invalid weapon id"))
    }
}
