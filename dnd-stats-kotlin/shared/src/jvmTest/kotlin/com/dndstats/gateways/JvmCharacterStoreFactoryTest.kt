package com.dndstats.gateways

import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Feet
import com.dndstats.domain.Level
import com.dndstats.domain.Name
import com.dndstats.domain.PlayState
import com.dndstats.domain.Species
import com.dndstats.domain.currentHitPoints
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.sql.DriverManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class JvmCharacterStoreFactoryTest {

    @TempDir
    lateinit var tempDir: File

    private val character =
        Character(
            CharacterDetails(name = Name("Bob"), species = Species("Human"), characterClass = CharacterClass.FIGHTER, level = Level(3))
        )

    @Test
    fun `creates the database file and schema when none exists`() {
        val dbFile = File(tempDir, "nested/dnd_stats.db")

        val store = createJvmCharacterStore(dbFile.absolutePath)
        val id = store.save(character)

        assertTrue(dbFile.exists())
        assertEquals(character, store.get(id))
    }

    @Test
    fun `characters persist when the store is reopened`() {
        val path = File(tempDir, "dnd_stats.db").absolutePath
        val id = createJvmCharacterStore(path).save(character)

        val reopened = createJvmCharacterStore(path)

        assertEquals(character, reopened.get(id))
        assertEquals(listOf(id), reopened.getAll().map { it.id })
    }

    @Test
    fun `characters in a version 4 database open at full hit points and speed 30 after migrating`() {
        val dbFile = File(tempDir, "v4.db")
        File("src/commonMain/sqldelight/databases/4.db").copyTo(dbFile)
        DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}").use { connection ->
            connection.createStatement().use { statement ->
                statement.execute(
                    "INSERT INTO character_record (id, name, species, character_class, level, " +
                        "strength, dexterity, constitution, intelligence, wisdom, charisma) " +
                        "VALUES ('$LEGACY_ID', 'Bob', 'Human', 'Fighter', 3, 15, 13, 14, 10, 12, 8)"
                )
                statement.execute("PRAGMA user_version = 4")
            }
        }

        val migrated = assertNotNull(createJvmCharacterStore(dbFile.absolutePath).get(Uuid.parse(LEGACY_ID)))

        assertEquals(PlayState(), migrated.playState)
        assertEquals(migrated.maxHitPoints(), migrated.currentHitPoints())
        assertEquals(Feet(30), migrated.details.speed)
    }

    private companion object {
        const val LEGACY_ID = "00000000-0000-0000-0000-000000000004"
    }
}
