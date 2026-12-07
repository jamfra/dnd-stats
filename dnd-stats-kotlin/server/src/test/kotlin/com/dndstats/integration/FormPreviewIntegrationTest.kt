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
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class FormPreviewIntegrationTest {

    private val aria =
        "name=Aria&species=Human&characterClass=Paladin&level=1&strength=15&dexterity=8&constitution=13&intelligence=10&wisdom=12&charisma=14"
    private val longsword = "name=Longsword&diceCount=1&dieSize=8&damageType=slashing&ability=Strength&magicBonus=1&proficient=true"

    private fun withApp(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        application {
            configureSerialization()
            configureStatusPages()
            configureRouting(buildUseCases(InMemoryCharacterStore()))
        }
        block()
    }

    private suspend fun HttpClient.postForm(path: String, body: String) = post(path) {
        contentType(ContentType.Application.FormUrlEncoded)
        header(HttpHeaders.Accept, "text/html")
        setBody(body)
    }

    private suspend fun HttpClient.page(path: String): Document =
        Jsoup.parse(get(path) { header(HttpHeaders.Accept, "text/html") }.bodyAsText())

    private suspend fun HttpClient.createAria(): String =
        postForm("/createCharacter", aria).headers[HttpHeaders.Location]!!.removePrefix("/character/")

    private fun Document.preview(key: String): String? = selectFirst("[data-preview=$key]")?.text()

    @Test
    fun `edit character form shows what each input leads to`() = withApp {
        val id = client.createAria()

        val form = client.page("/character/$id/edit")

        assertEquals("d10 hit die · WIS and CHA saves", form.preview("class"))
        assertEquals("+2", form.preview("modifier-strength"))
        assertEquals("−1", form.preview("modifier-dexterity"))
        assertEquals("Calculated: 9 (10 + DEX)", form.preview("calculated-armour-class"))
        assertEquals("11", form.preview("hit-points"))
        assertEquals("+2", form.preview("proficiency"))
    }

    @Test
    fun `new character form previews the default scores without class values`() = withApp {
        val form = client.page("/createCharacter")

        assertEquals("+0", form.preview("modifier-strength"))
        assertEquals("Calculated: 10 (10 + DEX)", form.preview("calculated-armour-class"))
        assertNull(form.preview("class"))
        assertNull(form.preview("hit-points"))
    }

    @Test
    fun `invalid character input still previews the valid parts`() = withApp {
        val response = client.postForm("/createCharacter", aria.replace("dexterity=8", "dexterity=0"))

        val form = Jsoup.parse(response.bodyAsText())
        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertEquals("+2", form.preview("modifier-strength"))
        assertNull(form.preview("modifier-dexterity"))
        assertNull(form.preview("calculated-armour-class"))
        assertEquals("d10 hit die · WIS and CHA saves", form.preview("class"))
    }

    @Test
    fun `edit weapon form previews attack and damage for the character`() = withApp {
        val id = client.createAria()
        client.postForm("/character/$id/weapons/new", longsword)
        val weaponId = client.page("/character/$id").selectFirst("tr[data-weapon-id]")!!.attr("data-weapon-id")

        val form = client.page("/character/$id/weapons/$weaponId/edit")

        assertEquals("For Aria", form.preview("for"))
        assertEquals("+5", form.preview("to-hit"))
        assertEquals("1d8 + 3 slashing", form.preview("damage"))
    }

    @Test
    fun `new weapon form has no preview until the weapon is valid`() = withApp {
        val id = client.createAria()

        val form = client.page("/character/$id/weapons/new")

        assertNull(form.selectFirst(".preview"))
    }

    @Test
    fun `weapon ability and magic bonus are segmented radio groups with the current value checked`() = withApp {
        val id = client.createAria()
        client.postForm("/character/$id/weapons/new", longsword)
        val weaponId = client.page("/character/$id").selectFirst("tr[data-weapon-id]")!!.attr("data-weapon-id")

        val form = client.page("/character/$id/weapons/$weaponId/edit")

        assertEquals(listOf("Strength", "Dexterity"), form.select(".segmented input[name=ability]").map { it.attr("value") })
        assertEquals(listOf("0", "1", "2", "3"), form.select(".segmented input[name=magicBonus]").map { it.attr("value") })
        assertEquals("Strength", form.selectFirst("input[name=ability][checked]")?.attr("value"))
        assertEquals("1", form.selectFirst("input[name=magicBonus][checked]")?.attr("value"))
    }
}
