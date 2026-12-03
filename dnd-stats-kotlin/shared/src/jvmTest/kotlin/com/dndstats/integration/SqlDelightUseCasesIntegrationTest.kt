package com.dndstats.integration

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dndstats.gateways.SqlDelightCharacterStore
import com.dndstats.gateways.db.DndStatsDatabase
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.CreateCharacter
import com.dndstats.usecases.DeleteCharacter
import com.dndstats.usecases.EditCharacter
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.ListCharacters
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Drives the real use cases against a file-backed SQLite store, reopening it to simulate an app restart. */
class SqlDelightUseCasesIntegrationTest {

    @TempDir
    lateinit var tempDir: File

    private val dbFile by lazy { File(tempDir, "dnd_stats.db") }

    private fun <T> withStore(block: (CharacterStore) -> T): T {
        val isNew = !dbFile.exists()
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
        try {
            if (isNew) DndStatsDatabase.Schema.create(driver)
            return block(SqlDelightCharacterStore(driver))
        } finally {
            driver.close()
        }
    }

    private val scores = CreateCharacter.Input.AbilityScoreInput(15, 13, 14, 10, 12, 8)

    @Test
    fun `created, edited and deleted characters persist across restarts`() {
        val (keptId, deletedId) = withStore { store ->
            val create = CreateCharacter(store)
            val kept = create.execute(CreateCharacter.Input("Aria", "Elf", "Paladin", 1, scores)).id
            val deleted = create.execute(CreateCharacter.Input("Borin", "Dwarf", "Fighter", 2, scores)).id
            kept to deleted
        }

        withStore { store ->
            EditCharacter(store).execute(
                EditCharacter.Input(
                    id = keptId,
                    name = "Aria the Valiant",
                    species = "Elf",
                    characterClass = "Paladin",
                    level = 5,
                    abilityScores = EditCharacter.Input.AbilityScoreInput(16, 14, 14, 10, 12, 16),
                    armorClassOverride = 18,
                )
            )
            DeleteCharacter(store).execute(DeleteCharacter.Input(deletedId))
        }

        withStore { store ->
            val list = ListCharacters(store).execute().characters
            assertEquals(listOf(keptId.toString()), list.map { it.id })

            val sheet = GetCharacterSheet(store).execute(GetCharacterSheet.Input(keptId)).sheet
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
