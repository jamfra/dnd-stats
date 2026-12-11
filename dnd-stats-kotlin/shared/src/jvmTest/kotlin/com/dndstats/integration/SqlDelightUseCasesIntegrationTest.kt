package com.dndstats.integration

import com.dndstats.gateways.SqlDelightCharacterStore
import com.dndstats.gateways.createJvmSqliteDriver
import com.dndstats.gateways.db.DndStatsDatabase
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.character.DeleteCharacter
import com.dndstats.usecases.character.EditCharacter
import com.dndstats.usecases.character.ListCharacters
import com.dndstats.usecases.sheet.GetCharacterSheet
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SqlDelightUseCasesIntegrationTest {

    @TempDir
    lateinit var tempDir: File

    private val dbFile by lazy { File(tempDir, "dnd_stats.db") }

    private fun <T> withStore(block: (CharacterStore) -> T): T {
        val isNew = !dbFile.exists()
        val driver = createJvmSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
        try {
            if (isNew) DndStatsDatabase.Schema.create(driver)
            return block(SqlDelightCharacterStore(driver))
        } finally {
            driver.close()
        }
    }

    private val scores = CharacterInput.AbilityScoreInput(15, 13, 14, 10, 12, 8)

    @Test
    fun `created, edited and deleted characters persist across restarts`() {
        val (keptId, deletedId) = withStore { store ->
            val create = CreateCharacter(store)
            val kept = assertIs<CreateCharacter.Output.Created>(
                create.execute(CreateCharacter.Input(CharacterInput("Aria", "Elf", ClassOption.PALADIN, 1, scores)))
            ).id
            val deleted = assertIs<CreateCharacter.Output.Created>(
                create.execute(CreateCharacter.Input(CharacterInput("Borin", "Dwarf", ClassOption.FIGHTER, 2, scores))),
            ).id
            kept to deleted
        }

        withStore { store ->
            val edited = EditCharacter(store).execute(
                EditCharacter.Input(
                    id = keptId,
                    character = CharacterInput(
                        name = "Aria the Valiant",
                        species = "Elf",
                        characterClass = ClassOption.PALADIN,
                        level = 5,
                        abilityScores = CharacterInput.AbilityScoreInput(16, 14, 14, 10, 12, 16),
                        armourClassOverride = 18,
                    ),
                )
            )
            assertEquals(EditCharacter.Output.Edited, edited)
            assertEquals(
                DeleteCharacter.Output.Deleted,
                DeleteCharacter(store).execute(DeleteCharacter.Input(deletedId))
            )
        }

        withStore { store ->
            val list = ListCharacters(store).execute().characters
            assertEquals(listOf(keptId), list.map { it.id })

            val sheet = assertIs<GetCharacterSheet.Output.Found>(
                GetCharacterSheet(store).execute(GetCharacterSheet.Input(keptId))
            ).sheet
            assertEquals("Aria the Valiant", sheet.name)
            assertEquals(5, sheet.level)
            assertEquals(18, sheet.armourClass)
            assertEquals(18, sheet.armourClassOverride)
            assertEquals(16, sheet.abilityScores.getValue("strength").score)
            assertEquals(16, sheet.abilityScores.getValue("charisma").score)
            assertTrue(sheet.abilityScores.getValue("charisma").proficient)
        }
    }
}
