package com.dndstats.gateways

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dndstats.domain.AbilityScores
import com.dndstats.domain.Character
import com.dndstats.gateways.db.DndStatsDatabase
import com.dndstats.usecases.CharacterStore
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SqlDelightCharacterStoreTest : CharacterStoreContractTest() {

    override fun createStore(): CharacterStore {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DndStatsDatabase.Schema.create(driver)
        return SqlDelightCharacterStore(driver)
    }

    @TempDir
    lateinit var tempDir: File

    private fun openFileStore(file: File): Pair<JdbcSqliteDriver, CharacterStore> {
        val isNew = !file.exists()
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        if (isNew) DndStatsDatabase.Schema.create(driver)
        return driver to SqlDelightCharacterStore(driver)
    }

    @Test
    fun `characters survive closing and reopening the database`() {
        val dbFile = File(tempDir, "dnd_stats.db")
        val character = Character(
            name = "Borin",
            species = "Dwarf",
            characterClass = "Fighter",
            level = 3,
            abilityScores = AbilityScores(17, 12, 16, 9, 11, 8),
            armourClassOverride = 16,
        )

        val (firstDriver, firstStore) = openFileStore(dbFile)
        val keptId = firstStore.save(character)
        val deletedId = firstStore.save(character)
        firstStore.delete(deletedId)
        firstDriver.close()

        val (secondDriver, secondStore) = openFileStore(dbFile)
        val all = secondStore.getAll()
        assertEquals(1, all.size)
        assertEquals(keptId, all.single().id)
        assertEquals(character, all.single().character)
        secondDriver.close()
        assertTrue(dbFile.exists())
    }
}
