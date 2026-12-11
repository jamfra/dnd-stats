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
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ApiContractIntegrationTest {

    private val store = InMemoryCharacterStore()
    private val useCases = buildUseCases(store)

    private val characterId = (
        useCases.createCharacter.execute(
            CreateCharacter.Input(
                CharacterInput("Aria", "Elf", ClassOption.PALADIN, 3, CharacterInput.AbilityScoreInput(16, 12, 14, 8, 10, 15), 18),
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

    private suspend fun ApplicationTestBuilder.getJson(path: String): JsonElement =
        Json.parseToJsonElement(client.get(path) { accept(ContentType.Application.Json) }.bodyAsText())

    @Test
    fun `character sheet JSON shape`() = withApp {
        val expected = Json.parseToJsonElement(
            """
            {
              "name": "Aria",
              "species": "Elf",
              "level": 3,
              "characterClass": "Paladin",
              "proficiencyBonus": 2,
              "abilityScores": {
                "strength": { "score": 16, "modifier": 3, "savingThrow": 3, "proficient": false },
                "dexterity": { "score": 12, "modifier": 1, "savingThrow": 1, "proficient": false },
                "constitution": { "score": 14, "modifier": 2, "savingThrow": 2, "proficient": false },
                "intelligence": { "score": 8, "modifier": -1, "savingThrow": -1, "proficient": false },
                "wisdom": { "score": 10, "modifier": 0, "savingThrow": 2, "proficient": true },
                "charisma": { "score": 15, "modifier": 2, "savingThrow": 4, "proficient": true }
              },
              "hitpoints": 28,
              "armourClass": 18,
              "armourClassOverride": 18,
              "speed": 30,
              "equipped": null,
              "weapons": [
                {
                  "id": "$weaponId",
                  "name": "Longsword",
                  "diceCount": 1,
                  "dieSize": 8,
                  "damageDice": "1d8",
                  "damageType": "slashing",
                  "ability": "Strength",
                  "magicBonus": 1,
                  "proficient": true,
                  "attackBonus": 6,
                  "damageBonus": 4
                }
              ]
            }
            """,
        )

        assertEquals(expected, getJson("/character/$characterId"))
    }

    @Test
    fun `character list JSON shape`() = withApp {
        val expected = Json.parseToJsonElement(
            """
            [
              {
                "id": "$characterId",
                "name": "Aria",
                "species": "Elf",
                "characterClass": "Paladin",
                "level": 3,
                "armourClass": 18,
                "hitpoints": 28
              }
            ]
            """,
        )

        assertEquals(expected, getJson("/"))
    }
}
