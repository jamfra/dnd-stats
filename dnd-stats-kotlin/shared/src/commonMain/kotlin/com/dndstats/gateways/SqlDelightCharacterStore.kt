package com.dndstats.gateways

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.dndstats.domain.Character
import com.dndstats.domain.LogEntry
import com.dndstats.domain.seals
import com.dndstats.gateways.db.DndStatsDatabase
import com.dndstats.gateways.db.Feature_record
import com.dndstats.gateways.db.Item_record
import com.dndstats.gateways.db.Spell_slot_spent
import com.dndstats.gateways.db.Weapon_record
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.StoredCharacter
import kotlin.uuid.Uuid

class SqlDelightCharacterStore(driver: SqlDriver) : CharacterStore {
    private val database by lazy {
        check(foreignKeysEnabled(driver)) { "SqlDelightCharacterStore requires a driver with foreign keys enabled" }
        DndStatsDatabase(driver)
    }
    private val characters by lazy { database.characterRecordQueries }
    private val weapons by lazy { database.weaponRecordQueries }
    private val conditions by lazy { database.conditionRecordQueries }
    private val features by lazy { database.featureRecordQueries }
    private val spellSlots by lazy { database.spellSlotSpentQueries }
    private val items by lazy { database.itemRecordQueries }
    private val logEntries by lazy { database.logEntryQueries }

    override fun save(character: Character): Uuid = atomically {
        val id = Uuid.random()
        val row = character.toRow()
        characters.insert(
            id = id.toString(),
            name = row.name,
            species = row.species,
            character_class = row.character_class,
            level = row.level,
            strength = row.strength,
            dexterity = row.dexterity,
            constitution = row.constitution,
            intelligence = row.intelligence,
            wisdom = row.wisdom,
            charisma = row.charisma,
            armour_class_override = row.armour_class_override,
            equipped_weapon_id = row.equipped_weapon_id,
            damage_taken = row.damage_taken,
            temporary_hit_points = row.temporary_hit_points,
            exhaustion_level = row.exhaustion_level,
            concentrating = row.concentrating,
            concentration_label = row.concentration_label,
            speed = row.speed,
            in_combat = row.in_combat,
            combat_round = row.combat_round,
            action_used = row.action_used,
            bonus_used = row.bonus_used,
            reaction_used = row.reaction_used,
            feet_moved = row.feet_moved,
            spent_hit_dice = row.spent_hit_dice,
            build_version = row.build_version,
            session = row.session,
        )
        insertChildren(id, character)
        id
    }

    override fun get(id: Uuid): Character? = atomically {
        characters.selectById(id.toString()).executeAsOneOrNull()?.let { record ->
            record.toDomain(
                ChildRecords(
                    weapons = weapons.selectByCharacter(record.id).executeAsList(),
                    conditions = conditions.selectByCharacter(record.id).executeAsList(),
                    features = features.selectByCharacter(record.id).executeAsList(),
                    spentSlots = spellSlots.selectByCharacter(record.id).executeAsList(),
                    items = items.selectByCharacter(record.id).executeAsList(),
                ),
            )
        }
    }

    override fun getAll(): List<StoredCharacter> = atomically {
        val weaponsByCharacter = weapons.selectAll().executeAsList().groupBy { it.character_id }
        val conditionsByCharacter = conditions.selectAll().executeAsList().groupBy({ it.character_id }, { it.condition })
        val featuresByCharacter = features.selectAll().executeAsList().groupBy { it.character_id }
        val slotsByCharacter = spellSlots.selectAll().executeAsList().groupBy { it.character_id }
        val itemsByCharacter = items.selectAll().executeAsList().groupBy { it.character_id }
        characters.selectAll().executeAsList().map {
            val children = ChildRecords(
                weapons = weaponsByCharacter[it.id].orEmpty(),
                conditions = conditionsByCharacter[it.id].orEmpty(),
                features = featuresByCharacter[it.id].orEmpty(),
                spentSlots = slotsByCharacter[it.id].orEmpty(),
                items = itemsByCharacter[it.id].orEmpty(),
            )
            StoredCharacter(Uuid.parse(it.id), it.toDomain(children))
        }
    }

    override fun delete(id: Uuid): Boolean = atomically {
        characters.deleteById(id.toString())
        characters.changes().executeAsOne() > 0
    }

    override fun update(id: Uuid, character: Character): Boolean = atomically {
        val row = character.toRow()
        characters.update(
            name = row.name,
            species = row.species,
            character_class = row.character_class,
            level = row.level,
            strength = row.strength,
            dexterity = row.dexterity,
            constitution = row.constitution,
            intelligence = row.intelligence,
            wisdom = row.wisdom,
            charisma = row.charisma,
            armour_class_override = row.armour_class_override,
            equipped_weapon_id = row.equipped_weapon_id,
            damage_taken = row.damage_taken,
            temporary_hit_points = row.temporary_hit_points,
            exhaustion_level = row.exhaustion_level,
            concentrating = row.concentrating,
            concentration_label = row.concentration_label,
            speed = row.speed,
            in_combat = row.in_combat,
            combat_round = row.combat_round,
            action_used = row.action_used,
            bonus_used = row.bonus_used,
            reaction_used = row.reaction_used,
            feet_moved = row.feet_moved,
            spent_hit_dice = row.spent_hit_dice,
            build_version = row.build_version,
            session = row.session,
            id = id.toString(),
        )
        val updated = characters.changes().executeAsOne() > 0
        if (updated) {
            weapons.deleteByCharacter(id.toString())
            conditions.deleteByCharacter(id.toString())
            features.deleteByCharacter(id.toString())
            spellSlots.deleteByCharacter(id.toString())
            items.deleteByCharacter(id.toString())
            insertChildren(id, character)
        }
        updated
    }

    override fun record(id: Uuid, character: Character, entry: LogEntry): Boolean = atomically {
        val updated = update(id, character)
        if (updated) {
            logEntries.selectUnsealed(id.toString()).executeAsList()
                .filter { entry.seals(it.session.toInt(), it.build_version.toInt()) }
                .forEach { logEntries.seal(it.id) }
            val event = entry.event.encode()
            logEntries.insert(
                id = entry.id.toString(),
                character_id = id.toString(),
                at = entry.at,
                round = entry.round?.toLong(),
                session = entry.session.toLong(),
                build_version = entry.buildVersion.toLong(),
                event_kind = event.kind,
                event_json = event.json,
                snapshot_json = entry.snapshot?.toJson(),
            )
        }
        updated
    }

    override fun log(id: Uuid): List<LogEntry> = atomically {
        logEntries.selectByCharacter(id.toString()).executeAsList().map { it.toDomain() }
    }

    override fun undo(id: Uuid, character: Character, entryId: Uuid): Boolean = atomically {
        val exists = logEntries.exists(entryId.toString(), id.toString()).executeAsOne() > 0
        val updated = exists && update(id, character)
        if (updated) logEntries.deleteById(entryId.toString(), id.toString())
        updated
    }

    override fun <R> atomically(block: () -> R): R = locked(this) { database.transactionWithResult { block() } }

    private fun insertChildren(characterId: Uuid, character: Character) {
        val owner = characterId.toString()
        character.weapons().forEach { insertWeapon(it.toRecord(owner)) }
        character.playState.conditions.forEach { conditions.insert(character_id = owner, condition = it.name) }
        character.features.forEach { insertFeature(it.toRecord(owner, character.playState.spent(it.id))) }
        character.items.forEach { insertItem(it.toRecord(owner)) }
        character.playState.spentSlots.forEach { (level, spent) ->
            spellSlots.insert(character_id = owner, slot_level = level.toLong(), spent = spent.toLong())
        }
    }

    private fun insertWeapon(record: Weapon_record) = weapons.insert(
        id = record.id,
        character_id = record.character_id,
        name = record.name,
        dice_count = record.dice_count,
        die_size = record.die_size,
        damage_type = record.damage_type,
        ability = record.ability,
        magic_bonus = record.magic_bonus,
        proficient = record.proficient,
    )

    private fun insertItem(record: Item_record) = items.insert(
        id = record.id,
        character_id = record.character_id,
        name = record.name,
        count = record.count,
        action_cost = record.action_cost,
        healing_dice_count = record.healing_dice_count,
        healing_die_size = record.healing_die_size,
        healing_bonus = record.healing_bonus,
    )

    private fun insertFeature(record: Feature_record) = features.insert(
        id = record.id,
        character_id = record.character_id,
        name = record.name,
        action_cost = record.action_cost,
        uses_kind = record.uses_kind,
        fixed_uses = record.fixed_uses,
        ability = record.ability,
        recharge = record.recharge,
        uses_spent = record.uses_spent,
    )

    private fun foreignKeysEnabled(driver: SqlDriver): Boolean =
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA foreign_keys",
            mapper = { cursor -> QueryResult.Value(cursor.next().value && cursor.getLong(0) == 1L) },
            parameters = 0,
        ).value
}

internal class ChildRecords(
    val weapons: List<Weapon_record>,
    val conditions: List<String>,
    val features: List<Feature_record>,
    val spentSlots: List<Spell_slot_spent>,
    val items: List<Item_record>,
)
