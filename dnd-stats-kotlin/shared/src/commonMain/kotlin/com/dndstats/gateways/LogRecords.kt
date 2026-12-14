package com.dndstats.gateways

import com.dndstats.domain.Combat
import com.dndstats.domain.Concentration
import com.dndstats.domain.Condition
import com.dndstats.domain.ExhaustionLevel
import com.dndstats.domain.Feet
import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.HitPoints
import com.dndstats.domain.LogEntry
import com.dndstats.domain.Name
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.PlayState
import com.dndstats.domain.SpellLevel
import com.dndstats.domain.Timestamp
import com.dndstats.domain.TurnSlot
import com.dndstats.domain.Vitality
import com.dndstats.gateways.db.Log_entry
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.uuid.Uuid

private val json = Json { ignoreUnknownKeys = true }

@Serializable
internal data class EventRecord(
    val name: String? = null,
    val amount: Int? = null,
    val from: Int? = null,
    val to: Int? = null,
)

@Serializable
internal data class CombatRecord(val round: Int, val action: Boolean, val bonus: Boolean, val reaction: Boolean, val feetMoved: Int)

@Serializable
internal data class SnapshotRecord(
    val damageTaken: Int,
    val temporaryHitPoints: Int,
    val conditions: List<String>,
    val exhaustionLevel: Int,
    val concentrating: Boolean,
    val concentrationLabel: String?,
    val spentUses: Map<String, Int>,
    val combat: CombatRecord?,
    val spentSlots: Map<String, Int>,
    val spentHitDice: Int,
    val session: Int,
    val itemCounts: Map<String, Int>,
)

internal class EncodedEvent(val kind: String, val json: String)

internal fun PlayEvent.encode(): EncodedEvent {
    val (kind, record) = toRecord()
    return EncodedEvent(kind, json.encodeToString(record))
}

private fun PlayEvent.toRecord(): Pair<String, EventRecord> = when (this) {
    is PlayEvent.Damage -> "DAMAGE" to EventRecord(amount = amount.value)
    is PlayEvent.Healed -> "HEALED" to EventRecord(amount = amount.value)
    is PlayEvent.TemporaryHitPointsGained -> "TEMPORARY_HIT_POINTS" to EventRecord(amount = amount.value)
    is PlayEvent.ConditionAdded -> "CONDITION_ADDED" to EventRecord(name = condition.name)
    is PlayEvent.ConditionRemoved -> "CONDITION_REMOVED" to EventRecord(name = condition.name)
    is PlayEvent.ExhaustionChanged -> "EXHAUSTION_CHANGED" to EventRecord(from = from.value, to = to.value)
    is PlayEvent.ConcentrationStarted -> "CONCENTRATION_STARTED" to EventRecord(name = concentration.label)
    PlayEvent.ConcentrationStopped -> "CONCENTRATION_STOPPED" to EventRecord()
    is PlayEvent.FeatureUsed -> "FEATURE_USED" to EventRecord(name = feature.value)
    is PlayEvent.FeatureRestored -> "FEATURE_RESTORED" to EventRecord(name = feature.value)
    is PlayEvent.SlotSpent -> "SLOT_SPENT" to EventRecord(amount = level.value)
    is PlayEvent.SlotRestored -> "SLOT_RESTORED" to EventRecord(amount = level.value)
    is PlayEvent.ItemUsed -> "ITEM_USED" to EventRecord(name = item.value, amount = healed?.value)
    is PlayEvent.ItemCountChanged -> "ITEM_COUNT_CHANGED" to EventRecord(name = item.value, from = from, to = to)
    is PlayEvent.ShortRested -> "SHORT_REST" to EventRecord(amount = healed.value, from = hitDice)
    PlayEvent.LongRested -> "LONG_REST" to EventRecord()
    PlayEvent.CombatStarted -> "COMBAT_STARTED" to EventRecord()
    is PlayEvent.TurnStarted -> "TURN_STARTED" to EventRecord(amount = round)
    PlayEvent.CombatEnded -> "COMBAT_ENDED" to EventRecord()
    is PlayEvent.Moved -> "MOVED" to EventRecord(from = from.value, to = to.value)
    is PlayEvent.TurnSlotChanged -> (if (used) "TURN_SLOT_USED" else "TURN_SLOT_CLEARED") to EventRecord(name = slot.name)
}

internal fun event(kind: String, encoded: String): PlayEvent {
    val r = json.decodeFromString<EventRecord>(encoded)
    return when (kind) {
        "DAMAGE" -> PlayEvent.Damage(HitPointAmount(r.amount()))
        "HEALED" -> PlayEvent.Healed(HitPoints(r.amount()))
        "TEMPORARY_HIT_POINTS" -> PlayEvent.TemporaryHitPointsGained(HitPointAmount(r.amount()))
        "CONDITION_ADDED" -> PlayEvent.ConditionAdded(r.condition())
        "CONDITION_REMOVED" -> PlayEvent.ConditionRemoved(r.condition())
        "EXHAUSTION_CHANGED" -> PlayEvent.ExhaustionChanged(ExhaustionLevel(r.from()), ExhaustionLevel(r.to()))
        "CONCENTRATION_STARTED" -> PlayEvent.ConcentrationStarted(Concentration(r.name))
        "CONCENTRATION_STOPPED" -> PlayEvent.ConcentrationStopped
        "FEATURE_USED" -> PlayEvent.FeatureUsed(Name(r.name()))
        "FEATURE_RESTORED" -> PlayEvent.FeatureRestored(Name(r.name()))
        "SLOT_SPENT" -> PlayEvent.SlotSpent(SpellLevel(r.amount()))
        "SLOT_RESTORED" -> PlayEvent.SlotRestored(SpellLevel(r.amount()))
        "ITEM_USED" -> PlayEvent.ItemUsed(Name(r.name()), r.amount?.let(::HitPoints))
        "ITEM_COUNT_CHANGED" -> PlayEvent.ItemCountChanged(Name(r.name()), r.from(), r.to())
        "SHORT_REST" -> PlayEvent.ShortRested(r.from(), HitPoints(r.amount()))
        "LONG_REST" -> PlayEvent.LongRested
        "COMBAT_STARTED" -> PlayEvent.CombatStarted
        "TURN_STARTED" -> PlayEvent.TurnStarted(r.amount())
        "COMBAT_ENDED" -> PlayEvent.CombatEnded
        "MOVED" -> PlayEvent.Moved(Feet(r.from()), Feet(r.to()))
        "TURN_SLOT_USED" -> PlayEvent.TurnSlotChanged(TurnSlot.valueOf(r.name()), true)
        "TURN_SLOT_CLEARED" -> PlayEvent.TurnSlotChanged(TurnSlot.valueOf(r.name()), false)
        else -> error("Unknown log event kind in database: $kind")
    }
}

private fun EventRecord.amount(): Int = checkNotNull(amount) { "Log event has no amount" }

private fun EventRecord.name(): String = checkNotNull(name) { "Log event has no name" }

private fun EventRecord.condition(): Condition =
    checkNotNull(Condition.parse(name())) { "Unknown condition in log: $name" }

private fun EventRecord.from(): Int = checkNotNull(from) { "Log event has no from" }

private fun EventRecord.to(): Int = checkNotNull(to) { "Log event has no to" }

internal fun PlayState.toSnapshotJson(): String = json.encodeToString(
    SnapshotRecord(
        damageTaken = vitality.damageTaken.value,
        temporaryHitPoints = vitality.temporaryHitPoints.value,
        conditions = conditions.map { it.name },
        exhaustionLevel = exhaustionLevel.value,
        concentrating = concentration != null,
        concentrationLabel = concentration?.label,
        spentUses = spentUses.mapKeys { it.key.toString() },
        combat = combat?.toRecord(),
        spentSlots = spentSlots.mapKeys { it.key.value.toString() },
        spentHitDice = vitality.spentHitDice,
        session = session,
        itemCounts = itemCounts.mapKeys { it.key.toString() },
    ),
)

internal fun snapshot(encoded: String): PlayState {
    val r = json.decodeFromString<SnapshotRecord>(encoded)
    return PlayState(
        vitality = Vitality(HitPoints(r.damageTaken), HitPoints(r.temporaryHitPoints), r.spentHitDice),
        conditions = r.conditions.map { Condition.valueOf(it) }.toSet(),
        exhaustionLevel = ExhaustionLevel(r.exhaustionLevel),
        concentration = if (r.concentrating) Concentration(r.concentrationLabel) else null,
        spentUses = r.spentUses.mapKeys { Uuid.parse(it.key) },
        combat = r.combat?.let { Combat(it.round, usedSlots(it.action, it.bonus, it.reaction), Feet(it.feetMoved)) },
        spentSlots = r.spentSlots.mapKeys { SpellLevel(it.key.toInt()) },
        session = r.session,
        itemCounts = r.itemCounts.filterValues { it > 0 }.mapKeys { Uuid.parse(it.key) },
    )
}

internal fun Log_entry.toDomain() = LogEntry(
    id = Uuid.parse(id),
    at = Timestamp(at),
    round = round?.toInt(),
    event = event(event_kind, event_json),
    snapshot = snapshot_json?.let { snapshot(it) },
    session = session.toInt(),
    buildVersion = build_version.toInt(),
)

private fun Combat.toRecord() =
    CombatRecord(round, isUsed(TurnSlot.ACTION), isUsed(TurnSlot.BONUS_ACTION), isUsed(TurnSlot.REACTION), feetMoved.value)

internal fun usedSlots(action: Boolean, bonus: Boolean, reaction: Boolean): Set<TurnSlot> = buildSet {
    if (action) add(TurnSlot.ACTION)
    if (bonus) add(TurnSlot.BONUS_ACTION)
    if (reaction) add(TurnSlot.REACTION)
}
