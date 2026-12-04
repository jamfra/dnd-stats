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
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class EquipWeaponIntegrationTest {

    private val aria =
        "name=Aria&species=Human&characterClass=Paladin&level=1&strength=15&dexterity=8&constitution=13&intelligence=10&wisdom=12&charisma=14"
    private val longsword = "name=Longsword&diceCount=1&dieSize=8&damageType=slashing&ability=Strength&magicBonus=1&proficient=true"
    private val dagger = "name=Dagger&diceCount=1&dieSize=4&damageType=piercing&ability=Dexterity&magicBonus=0&proficient=false"

    private fun withApp(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        application {
            configureSerialization()
            configureStatusPages()
            configureRouting(buildUseCases(InMemoryCharacterStore()))
        }
        block()
    }

    private suspend fun HttpClient.postForm(path: String, body: String = "") = post(path) {
        contentType(ContentType.Application.FormUrlEncoded)
        header(HttpHeaders.Accept, "text/html")
        setBody(body)
    }

    private suspend fun HttpClient.createCharacter(): String =
        postForm("/createCharacter", aria).headers[HttpHeaders.Location]!!.removePrefix("/character/")

    private suspend fun HttpClient.sheetJson(characterId: String) =
        Json.parseToJsonElement(
            get("/character/$characterId") { header(HttpHeaders.Accept, "application/json") }.bodyAsText()
        ).jsonObject

    private suspend fun HttpClient.sheetHtml(characterId: String) =
        get("/character/$characterId") { header(HttpHeaders.Accept, "text/html") }.bodyAsText()

    private suspend fun HttpClient.addWeapon(characterId: String, form: String): String {
        postForm("/character/$characterId/weapons/new", form)
        return sheetJson(characterId)["weapons"]!!.jsonArray.last().jsonObject["id"]!!.jsonPrimitive.content
    }

    @Test
    fun `sheet shows no weapon equipped and an equip action for each weapon`() = withApp {
        val id = client.createCharacter()
        val weaponId = client.addWeapon(id, longsword)

        val html = client.sheetHtml(id)

        assertTrue(html.contains("No weapon equipped"), html)
        assertTrue(html.contains("action=\"/character/$id/weapons/$weaponId/equip\""), html)
        assertEquals(JsonNull, client.sheetJson(id)["equipped"])
    }

    @Test
    fun `equipping a weapon shows its attack bonus and damage`() = withApp {
        val id = client.createCharacter()
        val weaponId = client.addWeapon(id, longsword)

        val response = client.postForm("/character/$id/weapons/$weaponId/equip")

        assertEquals(HttpStatusCode.Found, response.status)
        assertEquals("/character/$id", response.headers[HttpHeaders.Location])
        val html = client.sheetHtml(id)
        assertFalse(html.contains("No weapon equipped"), html)
        assertTrue(html.contains("Equipped: Longsword"), html)
        assertTrue(html.contains("Attack bonus: +5"), html)
        assertTrue(html.contains("Damage: 1d8 + 3 slashing"), html)
        assertFalse(html.contains("action=\"/character/$id/weapons/$weaponId/equip\""), html)
    }

    @Test
    fun `sheet JSON includes the equipped weapon`() = withApp {
        val id = client.createCharacter()
        val weaponId = client.addWeapon(id, longsword)
        client.postForm("/character/$id/weapons/$weaponId/equip")

        val expected = Json.parseToJsonElement(
            """
            {
              "weaponId": "$weaponId",
              "name": "Longsword",
              "attackBonus": 5,
              "damageDice": "1d8",
              "damageBonus": 3,
              "damageType": "slashing"
            }
            """,
        )

        assertEquals(expected, client.sheetJson(id)["equipped"])
    }

    @Test
    fun `negative damage bonus is shown with a minus sign`() = withApp {
        val id = client.createCharacter()
        val weaponId = client.addWeapon(id, dagger)

        client.postForm("/character/$id/weapons/$weaponId/equip")

        val html = client.sheetHtml(id)
        assertTrue(html.contains("Attack bonus: -1"), html)
        assertTrue(html.contains("Damage: 1d4 - 1 piercing"), html)
    }

    @Test
    fun `equipping another weapon replaces the equipped one`() = withApp {
        val id = client.createCharacter()
        val swordId = client.addWeapon(id, longsword)
        val daggerId = client.addWeapon(id, dagger)

        client.postForm("/character/$id/weapons/$swordId/equip")
        client.postForm("/character/$id/weapons/$daggerId/equip")

        assertEquals(daggerId, client.sheetJson(id)["equipped"]!!.jsonObject["weaponId"]!!.jsonPrimitive.content)
    }

    @Test
    fun `unequipping clears the equipped weapon`() = withApp {
        val id = client.createCharacter()
        val weaponId = client.addWeapon(id, longsword)
        client.postForm("/character/$id/weapons/$weaponId/equip")
        assertTrue(client.sheetHtml(id).contains("action=\"/character/$id/weapons/unequip\""))

        val response = client.postForm("/character/$id/weapons/unequip")

        assertEquals(HttpStatusCode.Found, response.status)
        assertTrue(client.sheetHtml(id).contains("No weapon equipped"))
        assertEquals(1, client.sheetJson(id)["weapons"]!!.jsonArray.size)
    }

    @Test
    fun `deleting the equipped weapon clears the equipped weapon`() = withApp {
        val id = client.createCharacter()
        val weaponId = client.addWeapon(id, longsword)
        client.postForm("/character/$id/weapons/$weaponId/equip")

        client.postForm("/character/$id/weapons/$weaponId/delete")

        assertEquals(JsonNull, client.sheetJson(id)["equipped"])
    }

    @Test
    fun `editing the character recalculates the attack bonus`() = withApp {
        val id = client.createCharacter()
        val weaponId = client.addWeapon(id, longsword)
        client.postForm("/character/$id/weapons/$weaponId/equip")

        client.postForm("/character/$id/edit", aria.replace("level=1", "level=5").replace("strength=15", "strength=18"))

        val html = client.sheetHtml(id)
        assertTrue(html.contains("Attack bonus: +8"), html)
        assertTrue(html.contains("Damage: 1d8 + 5 slashing"), html)
    }

    @Test
    fun `equipping an unknown weapon is not found`() = withApp {
        val id = client.createCharacter()

        val response = client.postForm("/character/$id/weapons/${Uuid.random()}/equip")

        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun `equipping for an unknown character is not found`() = withApp {
        val response = client.postForm("/character/${Uuid.random()}/weapons/${Uuid.random()}/equip")

        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun `unequipping for an unknown character is not found`() = withApp {
        val response = client.postForm("/character/${Uuid.random()}/weapons/unequip")

        assertEquals(HttpStatusCode.NotFound, response.status)
    }
}
