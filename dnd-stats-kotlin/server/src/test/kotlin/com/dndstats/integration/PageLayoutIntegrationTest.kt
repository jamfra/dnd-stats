package com.dndstats.integration

import com.dndstats.buildUseCases
import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.presentation.configureRouting
import com.dndstats.presentation.configureSerialization
import com.dndstats.presentation.configureStatusPages
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.WeaponAbilityOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.weapons.AddWeapon
import com.dndstats.usecases.weapons.WeaponInput
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.Executable
import kotlin.uuid.Uuid

class PageLayoutIntegrationTest {

    private val useCases = buildUseCases(InMemoryCharacterStore())

    private val characterId = (
        useCases.createCharacter.execute(
            CreateCharacter.Input(
                CharacterInput("Aria", "Elf", ClassOption.PALADIN, 3, CharacterInput.AbilityScoreInput(16, 12, 14, 8, 10, 15)),
            ),
        ) as CreateCharacter.Output.Created
        ).id

    private val weaponId = (
        useCases.addWeapon.execute(
            AddWeapon.Input(characterId, WeaponInput("Longsword", 1, 8, DamageTypeOption.SLASHING, WeaponAbilityOption.STRENGTH, 1, true)),
        ) as AddWeapon.Output.Added
        ).weaponId

    private fun withApp(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        application {
            configureSerialization()
            configureStatusPages()
            configureRouting(useCases)
        }
        block()
    }

    private suspend fun ApplicationTestBuilder.html(path: String) =
        client.get(path) { accept(ContentType.Text.Html) }.bodyAsText()

    private fun layoutChecks(page: String, html: String): List<Executable> {
        val expectations = mapOf(
            "has a title" to Regex("<title>[^<]+</title>"),
            "has a viewport meta" to Regex("name=\"viewport\""),
            "links the stylesheet" to Regex("<link[^>]*href=\"/static/styles.css\""),
            "wraps content in main" to Regex("<main>"),
        )
        return expectations.map { (description, pattern) ->
            Executable { assertTrue(pattern.containsMatchIn(html), "$page $description") }
        }
    }

    @Test
    fun `every HTML page uses the shared layout`() = withApp {
        val pages = mapOf(
            "list" to html("/"),
            "create form" to html("/createCharacter"),
            "sheet" to html("/character/$characterId"),
            "edit form" to html("/character/$characterId/edit"),
            "delete confirmation" to html("/character/$characterId/delete"),
            "new weapon form" to html("/character/$characterId/weapons/new"),
            "edit weapon form" to html("/character/$characterId/weapons/$weaponId/edit"),
            "not found" to html("/character/${Uuid.random()}"),
            "validation error" to client.submitForm("/createCharacter", parameters { append("name", "") }) {
                accept(ContentType.Text.Html)
            }.bodyAsText(),
        )

        assertAll(pages.flatMap { (page, body) -> layoutChecks(page, body) })
    }

    @Test
    fun `serves the stylesheet as css`() = withApp {
        val response = client.get("/static/styles.css")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(ContentType.Text.CSS, response.contentType()?.withoutParameters())
        assertTrue(response.bodyAsText().contains("--ink"))
    }
}
