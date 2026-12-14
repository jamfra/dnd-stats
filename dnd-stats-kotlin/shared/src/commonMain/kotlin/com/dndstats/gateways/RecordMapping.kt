package com.dndstats.gateways

import com.dndstats.domain.AbilityScore
import com.dndstats.domain.AbilityScores
import com.dndstats.domain.ActionCost
import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Combat
import com.dndstats.domain.Concentration
import com.dndstats.domain.Condition
import com.dndstats.domain.DamageType
import com.dndstats.domain.Dice
import com.dndstats.domain.Die
import com.dndstats.domain.ExhaustionLevel
import com.dndstats.domain.Feature
import com.dndstats.domain.Feet
import com.dndstats.domain.Healing
import com.dndstats.domain.HitPoints
import com.dndstats.domain.Item
import com.dndstats.domain.Level
import com.dndstats.domain.Name
import com.dndstats.domain.PlayState
import com.dndstats.domain.Recharge
import com.dndstats.domain.ScoreName
import com.dndstats.domain.Species
import com.dndstats.domain.SpellLevel
import com.dndstats.domain.TurnSlot
import com.dndstats.domain.UsesFormula
import com.dndstats.domain.Vitality
import com.dndstats.domain.Weapon
import com.dndstats.domain.WeaponAbility
import com.dndstats.domain.equippedWeapon
import com.dndstats.gateways.db.Character_record
import com.dndstats.gateways.db.Feature_record
import com.dndstats.gateways.db.Item_record
import com.dndstats.gateways.db.Weapon_record
import kotlin.uuid.Uuid

private const val USES_FIXED = "FIXED"
private const val USES_LEVEL = "LEVEL"
private const val USES_ABILITY = "ABILITY"

internal fun Character.toRow(): Character_record {
    val info = details
    return Character_record(
        seq = 0,
        id = "",
        name = info.name.value,
        species = info.species.value,
        character_class = info.characterClass.toRecord(),
        level = info.level.value.toLong(),
        strength = info.abilityScores.strength.value.toLong(),
        dexterity = info.abilityScores.dexterity.value.toLong(),
        constitution = info.abilityScores.constitution.value.toLong(),
        intelligence = info.abilityScores.intelligence.value.toLong(),
        wisdom = info.abilityScores.wisdom.value.toLong(),
        charisma = info.abilityScores.charisma.value.toLong(),
        armour_class_override = info.armourClassOverride?.toLong(),
        equipped_weapon_id = equippedWeapon()?.id?.toString(),
        damage_taken = playState.vitality.damageTaken.value.toLong(),
        temporary_hit_points = playState.vitality.temporaryHitPoints.value.toLong(),
        exhaustion_level = playState.exhaustionLevel.value.toLong(),
        concentrating = if (playState.concentration != null) 1L else 0L,
        concentration_label = playState.concentration?.label,
        speed = info.speed.value.toLong(),
        in_combat = flag(playState.combat != null),
        combat_round = (playState.combat?.round ?: 1).toLong(),
        action_used = flag(playState.combat?.isUsed(TurnSlot.ACTION) == true),
        bonus_used = flag(playState.combat?.isUsed(TurnSlot.BONUS_ACTION) == true),
        reaction_used = flag(playState.combat?.isUsed(TurnSlot.REACTION) == true),
        feet_moved = (playState.combat?.feetMoved ?: Feet.ZERO).value.toLong(),
        spent_hit_dice = playState.vitality.spentHitDice.toLong(),
        build_version = buildVersion.toLong(),
        session = playState.session.toLong(),
    )
}

internal fun Character_record.toDomain(children: ChildRecords): Character {
    val domainFeatures = children.features.map { it.toDomain() }
    return Character(
        equippedWeaponId = equipped_weapon_id?.let(Uuid::parse),
        details = toDetails(),
        weapons = children.weapons.map { it.toDomain() },
        features = domainFeatures,
        items = children.items.map { it.toDomain() },
        buildVersion = build_version.toInt(),
        playState = PlayState(
            vitality = Vitality(
                damageTaken = HitPoints(damage_taken.toInt()),
                temporaryHitPoints = HitPoints(temporary_hit_points.toInt()),
                spentHitDice = spent_hit_dice.toInt(),
            ),
            conditions = children.conditions.map { Condition.valueOf(it) }.toSet(),
            exhaustionLevel = ExhaustionLevel(exhaustion_level.toInt()),
            concentration = if (concentrating != 0L) Concentration(concentration_label) else null,
            combat = combat(),
            session = session.toInt(),
            spentSlots = children.spentSlots.associate { SpellLevel(it.slot_level.toInt()) to it.spent.toInt() },
            spentUses = children.features.filter { it.uses_spent > 0 }.associate { Uuid.parse(it.id) to it.uses_spent.toInt() },
            itemCounts = children.items.filter { it.count > 0 }.associate { Uuid.parse(it.id) to it.count.toInt() },
        ),
    )
}

private fun flag(value: Boolean): Long = if (value) 1L else 0L

private fun Character_record.combat(): Combat? =
    if (in_combat == 0L) {
        null
    } else {
        Combat(combat_round.toInt(), usedSlots(action_used != 0L, bonus_used != 0L, reaction_used != 0L), Feet(feet_moved.toInt()))
    }

private fun Character_record.toDetails() = CharacterDetails(
    name = Name(name),
    species = Species(species),
    characterClass = characterClass(character_class),
    level = Level(level.toInt()),
    abilityScores = AbilityScores(
        strength = AbilityScore(strength.toInt()),
        dexterity = AbilityScore(dexterity.toInt()),
        constitution = AbilityScore(constitution.toInt()),
        intelligence = AbilityScore(intelligence.toInt()),
        wisdom = AbilityScore(wisdom.toInt()),
        charisma = AbilityScore(charisma.toInt()),
    ),
    armourClassOverride = armour_class_override?.toInt(),
    speed = Feet(speed.toInt()),
)

internal fun Weapon.toRecord(characterId: String) = Weapon_record(
    seq = 0,
    id = id.toString(),
    character_id = characterId,
    name = name.value,
    dice_count = damageDice.count.toLong(),
    die_size = damageDice.die.sides.toLong(),
    damage_type = damageType.name,
    ability = ability.name,
    magic_bonus = magicBonus.toLong(),
    proficient = if (proficient) 1L else 0L,
)

private fun Weapon_record.toDomain() = Weapon(
    id = Uuid.parse(id),
    name = Name(name),
    damageDice = dice(dice_count, die_size),
    damageType = DamageType.valueOf(damage_type),
    ability = WeaponAbility.valueOf(ability),
    magicBonus = magic_bonus.toInt(),
    proficient = proficient != 0L,
)

internal fun Feature.toRecord(characterId: String, spent: Int) = Feature_record(
    seq = 0,
    id = id.toString(),
    character_id = characterId,
    name = name.value,
    action_cost = actionCost.name,
    uses_kind = when (uses) {
        is UsesFormula.Fixed -> USES_FIXED
        UsesFormula.CharacterLevel -> USES_LEVEL
        is UsesFormula.AbilityModifier -> USES_ABILITY
    },
    fixed_uses = (uses as? UsesFormula.Fixed)?.uses?.toLong(),
    ability = (uses as? UsesFormula.AbilityModifier)?.ability?.name,
    recharge = recharge.name,
    uses_spent = spent.toLong(),
)

private fun Feature_record.toDomain() = Feature(
    id = Uuid.parse(id),
    name = Name(name),
    actionCost = ActionCost.valueOf(action_cost),
    uses = when (uses_kind) {
        USES_FIXED -> UsesFormula.Fixed(checkNotNull(fixed_uses) { "Fixed feature $id has no uses" }.toInt())
        USES_LEVEL -> UsesFormula.CharacterLevel
        USES_ABILITY -> UsesFormula.AbilityModifier(ScoreName.valueOf(checkNotNull(ability) { "Feature $id has no ability" }))
        else -> error("Unknown uses kind in database: $uses_kind")
    },
    recharge = Recharge.valueOf(recharge),
)

internal fun Item.toRecord(characterId: String, count: Int) = Item_record(
    seq = 0,
    id = id.toString(),
    character_id = characterId,
    name = name.value,
    count = count.toLong(),
    action_cost = actionCost?.name,
    healing_dice_count = healing?.dice?.count?.toLong(),
    healing_die_size = healing?.dice?.die?.sides?.toLong(),
    healing_bonus = healing?.bonus?.toLong(),
)

private fun Item_record.toDomain() = Item(
    id = Uuid.parse(id),
    name = Name(name),
    actionCost = action_cost?.let { ActionCost.valueOf(it) },
    healing = healing_dice_count?.let {
        Healing(dice(it, checkNotNull(healing_die_size)), checkNotNull(healing_bonus).toInt())
    },
)

private fun dice(count: Long, sides: Long) =
    Dice(count.toInt(), checkNotNull(Die.parse(sides.toInt())) { "Unknown die in database: d$sides" })

private fun CharacterClass.toRecord(): String = name.lowercase().replaceFirstChar { it.uppercase() }

private fun characterClass(record: String): CharacterClass =
    CharacterClass.entries.firstOrNull { it.toRecord() == record } ?: error("Unknown character class in database: $record")
