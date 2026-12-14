package com.dndstats.gateways

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dndstats.domain.AbilityScore
import com.dndstats.domain.AbilityScores
import com.dndstats.domain.ActionCost
import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Concentration
import com.dndstats.domain.Condition
import com.dndstats.domain.DamageType
import com.dndstats.domain.Dice
import com.dndstats.domain.Die
import com.dndstats.domain.ExhaustionLevel
import com.dndstats.domain.Feature
import com.dndstats.domain.Feet
import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.HitPoints
import com.dndstats.domain.Level
import com.dndstats.domain.LogEntry
import com.dndstats.domain.Name
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Recharge
import com.dndstats.domain.Species
import com.dndstats.domain.SpellLevel
import com.dndstats.domain.Timestamp
import com.dndstats.domain.TurnSlot
import com.dndstats.domain.UsesFormula
import com.dndstats.domain.Weapon
import com.dndstats.domain.WeaponAbility
import com.dndstats.domain.addCondition
import com.dndstats.domain.addFeature
import com.dndstats.domain.addWeapon
import com.dndstats.gateways.db.DndStatsDatabase
import com.dndstats.usecases.CharacterStore
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class SqlDelightCharacterStoreTest : CharacterStoreContractTest() {

    override fun createStore(): CharacterStore {
        val driver = createJvmSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DndStatsDatabase.Schema.create(driver)
        return SqlDelightCharacterStore(driver)
    }

    private val longsword = Weapon(
        id = Uuid.random(),
        name = Name("Longsword"),
        damageDice = Dice(1, Die.D8),
        damageType = DamageType.SLASHING,
        ability = WeaponAbility.STRENGTH,
        magicBonus = 1,
        proficient = true,
    )

    @Test
    fun `deleting a character removes its weapons`() {
        val driver = createJvmSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DndStatsDatabase.Schema.create(driver)
        val store = SqlDelightCharacterStore(driver)
        val weapons = DndStatsDatabase(driver).weaponRecordQueries
        val id = store.save(
            Character(CharacterDetails(Name("Aria"), Species("Elf"), CharacterClass.PALADIN, Level(1))).addWeapon(longsword)
        )
        assertEquals(1, weapons.count().executeAsOne())

        store.delete(id)

        assertEquals(0, weapons.count().executeAsOne())
    }

    @Test
    fun `deleting a character removes its conditions`() {
        val driver = createJvmSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DndStatsDatabase.Schema.create(driver)
        val store = SqlDelightCharacterStore(driver)
        val conditions = DndStatsDatabase(driver).conditionRecordQueries
        val id = store.save(
            Character(CharacterDetails(Name("Aria"), Species("Elf"), CharacterClass.PALADIN, Level(1))).addCondition(Condition.POISONED)
        )
        assertEquals(1, conditions.count().executeAsOne())

        store.delete(id)

        assertEquals(0, conditions.count().executeAsOne())
    }

    @Test
    fun `deleting a character removes its features`() {
        val driver = createJvmSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DndStatsDatabase.Schema.create(driver)
        val store = SqlDelightCharacterStore(driver)
        val features = DndStatsDatabase(driver).featureRecordQueries
        val surge =
            Feature(Uuid.random(), Name("Action Surge"), ActionCost.FREE, UsesFormula.Fixed(1), Recharge.SHORT_REST)
        val id = store.save(Character(CharacterDetails(Name("Aria"), Species("Elf"), CharacterClass.PALADIN, Level(1))).addFeature(surge))
        assertEquals(1, features.count().executeAsOne())

        store.delete(id)

        assertEquals(0, features.count().executeAsOne())
    }

    @Test
    fun `every play event round trips through the log with its stored kind`() {
        val driver = createJvmSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DndStatsDatabase.Schema.create(driver)
        val store = SqlDelightCharacterStore(driver)
        val aria = Character(CharacterDetails(Name("Aria"), Species("Elf"), CharacterClass.PALADIN, Level(1)))
        val id = store.save(aria)

        ALL_EVENTS.forEach { (_, event) -> store.record(id, aria, LogEntry(Uuid.random(), Timestamp(0), null, event, null, 1, 0)) }

        assertEquals(ALL_EVENTS.map { it.second }, store.log(id).map { it.event })
        val rows = DndStatsDatabase(driver).logEntryQueries.selectByCharacter(id.toString()).executeAsList()
        val kinds = rows.map { it.event_kind }
        assertEquals(ALL_EVENTS.map { it.first }, kinds)
    }

    @Test
    fun `log events store condition names and still read older display names`() {
        assertEquals("""{"name":"POISONED"}""", PlayEvent.ConditionAdded(Condition.POISONED).encode().json)
        assertEquals(PlayEvent.ConditionAdded(Condition.POISONED), event("CONDITION_ADDED", """{"name":"Poisoned"}"""))
    }

    @Test
    fun `deleting a character removes its log entries`() {
        val driver = createJvmSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DndStatsDatabase.Schema.create(driver)
        val store = SqlDelightCharacterStore(driver)
        val log = DndStatsDatabase(driver).logEntryQueries
        val aria = Character(CharacterDetails(Name("Aria"), Species("Elf"), CharacterClass.PALADIN, Level(1)))
        val id = store.save(aria)
        store.record(id, aria, LogEntry(Uuid.random(), Timestamp(0), null, PlayEvent.CombatStarted, aria.playState, 1, 0))
        assertEquals(1, log.count().executeAsOne())

        store.delete(id)

        assertEquals(0, log.count().executeAsOne())
    }

    @Test
    fun `migrating a version 1 database keeps characters and allows weapons`() {
        val driver = createJvmSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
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
        assertEquals("Old Timer", stored.character.details.name.value)
        store.update(stored.id, stored.character.addWeapon(longsword))
        assertEquals(listOf(longsword), assertNotNull(store.get(stored.id)).weapons)
    }

    @Test
    fun `refuses a driver without foreign keys enabled`() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DndStatsDatabase.Schema.create(driver)

        val store = SqlDelightCharacterStore(driver)

        assertFailsWith<IllegalStateException> { store.getAll() }
    }

    @Test
    fun `weapons cannot reference a missing character`() {
        val driver = createJvmSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DndStatsDatabase.Schema.create(driver)

        assertFailsWith<Exception> { insertWeapon(driver, characterId = Uuid.random().toString()) }
    }

    @Test
    fun `migrating a version 2 database keeps weapons, drops orphans and cascades deletes`() {
        val dbFile = File(tempDir, "v2.db")
        File(VERSION_2_SNAPSHOT).copyTo(dbFile)
        val driver = createJvmSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
        val characterId = Uuid.random()
        driver.execute(
            null,
            "INSERT INTO character_record (id, name, species, character_class, level, strength, dexterity, " +
                "constitution, intelligence, wisdom, charisma, armour_class_override) " +
                "VALUES ('$characterId', 'Old Timer', 'Human', 'Fighter', 4, 16, 12, 14, 10, 10, 8, NULL)",
            0,
        )
        insertWeapon(driver, characterId = characterId.toString(), weaponId = longsword.id.toString())
        insertWeapon(driver, characterId = Uuid.random().toString())

        DndStatsDatabase.Schema.migrate(driver, 2, DndStatsDatabase.Schema.version)

        val store = SqlDelightCharacterStore(driver)
        val weapons = DndStatsDatabase(driver).weaponRecordQueries
        assertEquals(listOf(longsword.id), assertNotNull(store.get(characterId)).weapons.map { it.id })
        assertEquals(1, weapons.count().executeAsOne())
        store.delete(characterId)
        assertEquals(0, weapons.count().executeAsOne())
        driver.close()
    }

    private fun insertWeapon(driver: JdbcSqliteDriver, characterId: String, weaponId: String = Uuid.random().toString()) {
        driver.execute(
            null,
            "INSERT INTO weapon_record (id, character_id, name, dice_count, die_size, damage_type, ability, magic_bonus, proficient) " +
                "VALUES ('$weaponId', '$characterId', 'Longsword', 1, 8, 'SLASHING', 'STRENGTH', 1, 1)",
            0,
        )
    }

    @TempDir
    lateinit var tempDir: File

    private fun openFileStore(file: File): Pair<JdbcSqliteDriver, CharacterStore> {
        val isNew = !file.exists()
        val driver = createJvmSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        if (isNew) DndStatsDatabase.Schema.create(driver)
        return driver to SqlDelightCharacterStore(driver)
    }

    @Test
    fun `characters survive closing and reopening the database`() {
        val dbFile = File(tempDir, "dnd_stats.db")
        val character = Character(
            CharacterDetails(
                name = Name("Borin"),
                species = Species("Dwarf"),
                characterClass = CharacterClass.FIGHTER,
                level = Level(3),
                abilityScores = AbilityScores(
                    AbilityScore(17),
                    AbilityScore(12),
                    AbilityScore(16),
                    AbilityScore(9),
                    AbilityScore(11),
                    AbilityScore(8)
                ),
                armourClassOverride = 16,
            )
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

private const val VERSION_2_SNAPSHOT = "src/commonMain/sqldelight/databases/2.db"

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

private val ALL_EVENTS: List<Pair<String, PlayEvent>> = listOf(
    "DAMAGE" to PlayEvent.Damage(HitPointAmount(5)),
    "HEALED" to PlayEvent.Healed(HitPoints(4)),
    "TEMPORARY_HIT_POINTS" to PlayEvent.TemporaryHitPointsGained(HitPointAmount(3)),
    "CONDITION_ADDED" to PlayEvent.ConditionAdded(Condition.POISONED),
    "CONDITION_REMOVED" to PlayEvent.ConditionRemoved(Condition.PRONE),
    "EXHAUSTION_CHANGED" to PlayEvent.ExhaustionChanged(ExhaustionLevel(1), ExhaustionLevel(2)),
    "CONCENTRATION_STARTED" to PlayEvent.ConcentrationStarted(Concentration("Bless")),
    "CONCENTRATION_STARTED" to PlayEvent.ConcentrationStarted(Concentration()),
    "CONCENTRATION_STOPPED" to PlayEvent.ConcentrationStopped,
    "FEATURE_USED" to PlayEvent.FeatureUsed(Name("Second Wind")),
    "FEATURE_RESTORED" to PlayEvent.FeatureRestored(Name("Second Wind")),
    "SLOT_SPENT" to PlayEvent.SlotSpent(SpellLevel(1)),
    "SLOT_RESTORED" to PlayEvent.SlotRestored(SpellLevel(2)),
    "ITEM_USED" to PlayEvent.ItemUsed(Name("Potion of healing"), HitPoints(7)),
    "ITEM_USED" to PlayEvent.ItemUsed(Name("Rope"), null),
    "ITEM_COUNT_CHANGED" to PlayEvent.ItemCountChanged(Name("Arrow"), 20, 19),
    "SHORT_REST" to PlayEvent.ShortRested(2, HitPoints(9)),
    "LONG_REST" to PlayEvent.LongRested,
    "COMBAT_STARTED" to PlayEvent.CombatStarted,
    "TURN_STARTED" to PlayEvent.TurnStarted(2),
    "COMBAT_ENDED" to PlayEvent.CombatEnded,
    "MOVED" to PlayEvent.Moved(Feet(0), Feet(15)),
    "TURN_SLOT_USED" to PlayEvent.TurnSlotChanged(TurnSlot.REACTION, true),
    "TURN_SLOT_CLEARED" to PlayEvent.TurnSlotChanged(TurnSlot.ACTION, false),
)
