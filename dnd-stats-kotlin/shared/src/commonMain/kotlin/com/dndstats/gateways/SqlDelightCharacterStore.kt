package com.dndstats.gateways

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.dndstats.domain.AbilityScores
import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Concentration
import com.dndstats.domain.Condition
import com.dndstats.domain.DamageDice
import com.dndstats.domain.DamageType
import com.dndstats.domain.PlayState
import com.dndstats.domain.Weapon
import com.dndstats.domain.WeaponAbility
import com.dndstats.gateways.db.Character_record
import com.dndstats.gateways.db.DndStatsDatabase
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

    override fun save(character: Character): Uuid = database.transactionWithResult {
        val id = Uuid.random()
        val info = character.details()
        characters.insert(
            id = id.toString(),
            name = info.name,
            species = info.species,
            character_class = info.characterClass.displayName,
            level = info.level.toLong(),
            strength = info.abilityScores.strength.toLong(),
            dexterity = info.abilityScores.dexterity.toLong(),
            constitution = info.abilityScores.constitution.toLong(),
            intelligence = info.abilityScores.intelligence.toLong(),
            wisdom = info.abilityScores.wisdom.toLong(),
            charisma = info.abilityScores.charisma.toLong(),
            armour_class_override = info.armourClassOverride?.toLong(),
            equipped_weapon_id = character.equippedWeapon()?.id?.toString(),
            damage_taken = character.playState.damageTaken.toLong(),
            temporary_hit_points = character.playState.temporaryHitPoints.toLong(),
            exhaustion_level = character.playState.exhaustionLevel.toLong(),
            concentrating = if (character.playState.concentration != null) 1L else 0L,
            concentration_label = character.playState.concentration?.label,
        )
        insertWeapons(id, character.weapons())
        insertConditions(id, character.playState.conditions)
        id
    }

    override fun get(id: Uuid): Character? = database.transactionWithResult {
        characters.selectById(id.toString()).executeAsOneOrNull()
            ?.let { record ->
                record.toDomain(
                    weapons.selectByCharacter(record.id).executeAsList(),
                    conditions.selectByCharacter(record.id).executeAsList(),
                )
            }
    }

    override fun getAll(): List<StoredCharacter> = database.transactionWithResult {
        val weaponsByCharacter = weapons.selectAll().executeAsList().groupBy { it.character_id }
        val conditionsByCharacter = conditions.selectAll().executeAsList().groupBy({ it.character_id }, { it.condition })
        characters.selectAll().executeAsList().map {
            StoredCharacter(
                Uuid.parse(it.id),
                it.toDomain(weaponsByCharacter[it.id].orEmpty(), conditionsByCharacter[it.id].orEmpty()),
            )
        }
    }

    override fun delete(id: Uuid): Boolean = database.transactionWithResult {
        characters.deleteById(id.toString())
        characters.changes().executeAsOne() > 0
    }

    override fun update(id: Uuid, character: Character): Boolean = database.transactionWithResult {
        val info = character.details()
        characters.update(
            name = info.name,
            species = info.species,
            character_class = info.characterClass.displayName,
            level = info.level.toLong(),
            strength = info.abilityScores.strength.toLong(),
            dexterity = info.abilityScores.dexterity.toLong(),
            constitution = info.abilityScores.constitution.toLong(),
            intelligence = info.abilityScores.intelligence.toLong(),
            wisdom = info.abilityScores.wisdom.toLong(),
            charisma = info.abilityScores.charisma.toLong(),
            armour_class_override = info.armourClassOverride?.toLong(),
            equipped_weapon_id = character.equippedWeapon()?.id?.toString(),
            damage_taken = character.playState.damageTaken.toLong(),
            temporary_hit_points = character.playState.temporaryHitPoints.toLong(),
            exhaustion_level = character.playState.exhaustionLevel.toLong(),
            concentrating = if (character.playState.concentration != null) 1L else 0L,
            concentration_label = character.playState.concentration?.label,
            id = id.toString(),
        )
        val updated = characters.changes().executeAsOne() > 0
        if (updated) {
            weapons.deleteByCharacter(id.toString())
            insertWeapons(id, character.weapons())
            conditions.deleteByCharacter(id.toString())
            insertConditions(id, character.playState.conditions)
        }
        updated
    }

    private fun insertWeapons(characterId: Uuid, list: List<Weapon>) {
        list.forEach { weapon ->
            weapons.insert(
                id = weapon.id.toString(),
                character_id = characterId.toString(),
                name = weapon.name,
                dice_count = weapon.damageDice.count.toLong(),
                die_size = weapon.damageDice.dieSize.toLong(),
                damage_type = weapon.damageType.name,
                ability = weapon.ability.name,
                magic_bonus = weapon.magicBonus.toLong(),
                proficient = if (weapon.proficient) 1L else 0L,
            )
        }
    }

    private fun insertConditions(characterId: Uuid, set: Set<Condition>) {
        set.forEach { conditions.insert(character_id = characterId.toString(), condition = it.name) }
    }

    private fun foreignKeysEnabled(driver: SqlDriver): Boolean =
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA foreign_keys",
            mapper = { cursor -> QueryResult.Value(cursor.next().value && cursor.getLong(0) == 1L) },
            parameters = 0,
        ).value

    private fun Character_record.toDomain(weaponRecords: List<Weapon_record>, conditionNames: List<String>) = Character(
        equippedWeaponId = equipped_weapon_id?.let(Uuid::parse),
        details = CharacterDetails(
            name = name,
            species = species,
            characterClass = CharacterClass.from(character_class) ?: error("Unknown character class in database: $character_class"),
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
        ),
        weapons = weaponRecords.map { it.toDomain() },
        playState = PlayState(
            damageTaken = damage_taken.toInt(),
            temporaryHitPoints = temporary_hit_points.toInt(),
            conditions = conditionNames.map { Condition.valueOf(it) }.toSet(),
            exhaustionLevel = exhaustion_level.toInt(),
            concentration = if (concentrating != 0L) Concentration(concentration_label) else null,
        ),
    )

    private fun Weapon_record.toDomain() = Weapon(
        id = Uuid.parse(id),
        name = name,
        damageDice = DamageDice(dice_count.toInt(), die_size.toInt()),
        damageType = DamageType.valueOf(damage_type),
        ability = WeaponAbility.valueOf(ability),
        magicBonus = magic_bonus.toInt(),
        proficient = proficient != 0L,
    )
}
