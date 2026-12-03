package com.dndstats.gateways

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dndstats.domain.AbilityScores
import com.dndstats.domain.Character
import com.dndstats.domain.DamageDice
import com.dndstats.domain.DamageType
import com.dndstats.domain.Weapon
import com.dndstats.domain.WeaponAbility
import com.dndstats.gateways.db.DndStatsDatabase
import com.dndstats.usecases.CharacterStore
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.uuid.Uuid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SqlDelightCharacterStoreTest : CharacterStoreContractTest() {

    override fun createStore(): CharacterStore {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DndStatsDatabase.Schema.create(driver)
        return SqlDelightCharacterStore(driver)
    }

    private val longsword = Weapon(
        id = Uuid.random(),
        name = "Longsword",
        damageDice = DamageDice(1, 8),
        damageType = DamageType.SLASHING,
        ability = WeaponAbility.STRENGTH,
        magicBonus = 1,
        proficient = true,
    )

    @Test
    fun `deleting a character removes its weapons`() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DndStatsDatabase.Schema.create(driver)
        val store = SqlDelightCharacterStore(driver)
        val weapons = DndStatsDatabase(driver).weaponRecordQueries
        val id = store.save(Character("Aria", "Elf", "Paladin", 1).addWeapon(longsword))
        assertEquals(1, weapons.count().executeAsOne())

        store.delete(id)

        assertEquals(0, weapons.count().executeAsOne())
    }

    @Test
    fun `migrating a version 1 database keeps characters and allows weapons`() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        driver.execute(null, VERSION_1_SCHEMA, 0)
        driver.execute(
            null,
            "INSERT INTO character_record (id, name, species, character_class, level, strength, dexterity, " +
                "constitution, intelligence, wisdom, charisma, armour_class_override) " +
                "VALUES ('${Uuid.random()}', 'Old Timer', 'Human', 'Fighter', 4, 16, 12, 14, 10, 10, 8, NULL)",
            0,
        )

        DndStatsDatabase.Schema.migrate(driver, 1, DndStatsDatabase.Schema.version)

        val store = SqlDelightCharacterStore(driver)
        val stored = store.getAll().single()
        assertEquals("Old Timer", stored.character.basicInfo().name)
        store.update(stored.id, stored.character.addWeapon(longsword))
        assertEquals(listOf(longsword), store.get(stored.id).weapons())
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

private val VERSION_1_SCHEMA = """
    CREATE TABLE character_record (
        seq INTEGER PRIMARY KEY AUTOINCREMENT,
        id TEXT NOT NULL UNIQUE,
        name TEXT NOT NULL,
        species TEXT NOT NULL,
        character_class TEXT NOT NULL,
        level INTEGER NOT NULL,
        strength INTEGER NOT NULL,
        dexterity INTEGER NOT NULL,
        constitution INTEGER NOT NULL,
        intelligence INTEGER NOT NULL,
        wisdom INTEGER NOT NULL,
        charisma INTEGER NOT NULL,
        armour_class_override INTEGER
    )
""".trimIndent()
