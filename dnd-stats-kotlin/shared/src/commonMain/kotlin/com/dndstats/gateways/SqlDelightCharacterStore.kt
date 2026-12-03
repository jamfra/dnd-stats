package com.dndstats.gateways

import app.cash.sqldelight.db.SqlDriver
import com.dndstats.domain.AbilityScores
import com.dndstats.domain.Character
import com.dndstats.domain.ScoreName
import com.dndstats.gateways.db.Character_record
import com.dndstats.gateways.db.DndStatsDatabase
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.StoredCharacter
import kotlin.uuid.Uuid

/**
 * SQLite-backed [CharacterStore]. Platform-agnostic: the caller supplies the [SqlDriver]
 * (AndroidSqliteDriver on device, JdbcSqliteDriver in JVM tests).
 */
class SqlDelightCharacterStore(driver: SqlDriver) : CharacterStore {
    private val queries = DndStatsDatabase(driver).characterRecordQueries

    override fun save(character: Character): Uuid {
        val id = Uuid.random()
        val info = character.basicInfo()
        queries.insert(
            id = id.toString(),
            name = info.name,
            species = info.species,
            character_class = info.characterClass,
            level = info.level.toLong(),
            strength = character.score(ScoreName.STRENGTH),
            dexterity = character.score(ScoreName.DEXTERITY),
            constitution = character.score(ScoreName.CONSTITUTION),
            intelligence = character.score(ScoreName.INTELLIGENCE),
            wisdom = character.score(ScoreName.WISDOM),
            charisma = character.score(ScoreName.CHARISMA),
            armour_class_override = info.armourClassOverride?.toLong(),
        )
        return id
    }

    override fun get(id: Uuid): Character =
        queries.selectById(id.toString()).executeAsOneOrNull()?.toDomain()
            ?: throw NoSuchElementException("No character with id: $id")

    override fun getAll(): List<StoredCharacter> =
        queries.selectAll().executeAsList().map { StoredCharacter(Uuid.parse(it.id), it.toDomain()) }

    override fun delete(id: Uuid): Boolean = queries.transactionWithResult {
        queries.deleteById(id.toString())
        queries.changes().executeAsOne() > 0
    }

    override fun update(id: Uuid, character: Character): Boolean = queries.transactionWithResult {
        val info = character.basicInfo()
        queries.update(
            name = info.name,
            species = info.species,
            character_class = info.characterClass,
            level = info.level.toLong(),
            strength = character.score(ScoreName.STRENGTH),
            dexterity = character.score(ScoreName.DEXTERITY),
            constitution = character.score(ScoreName.CONSTITUTION),
            intelligence = character.score(ScoreName.INTELLIGENCE),
            wisdom = character.score(ScoreName.WISDOM),
            charisma = character.score(ScoreName.CHARISMA),
            armour_class_override = info.armourClassOverride?.toLong(),
            id = id.toString(),
        )
        queries.changes().executeAsOne() > 0
    }

    private fun Character.score(name: ScoreName): Long = getStat(name).score.toLong()

    private fun Character_record.toDomain() = Character(
        name = name,
        species = species,
        characterClass = character_class,
        level = level.toInt(),
        abilityScores = AbilityScores(
            strength = strength.toInt(),
            dexterity = dexterity.toInt(),
            constitution = constitution.toInt(),
            intelligence = intelligence.toInt(),
            wisdom = wisdom.toInt(),
            charisma = charisma.toInt(),
        ),
        armourClassOverride = armour_class_override?.toInt(),
    )
}
