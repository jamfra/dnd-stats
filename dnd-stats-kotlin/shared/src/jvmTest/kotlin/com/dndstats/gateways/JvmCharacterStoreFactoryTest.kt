package com.dndstats.gateways

import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JvmCharacterStoreFactoryTest {

    @TempDir
    lateinit var tempDir: File

    private val character =
        Character(CharacterDetails(name = "Bob", species = "Human", characterClass = CharacterClass.FIGHTER, level = 3))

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
}
