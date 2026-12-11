package com.dndstats.gateways

import com.dndstats.domain.Combat
import com.dndstats.domain.Concentration
import com.dndstats.domain.Condition
import com.dndstats.domain.LogEntry
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.PlaySnapshot
import com.dndstats.domain.PlayState
import com.dndstats.domain.TurnSlot
import com.dndstats.gateways.db.Log_entry
import com.dndstats.usecases.LogEventKind
import com.dndstats.usecases.toLogEvent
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

internal fun PlayEvent.kind(): String = toLogEvent().kind.name

internal fun PlayEvent.toJson(): String {
    val event = toLogEvent()
    return json.encodeToString(EventRecord(event.name ?: event.slot?.name, event.amount, event.from, event.to))
}

internal fun event(kind: String, encoded: String): PlayEvent {
    val decode = DECODERS[LogEventKind.valueOf(kind)] ?: error("Unknown log event kind in database: $kind")
    return decode(json.decodeFromString<EventRecord>(encoded))
}

private fun EventRecord.amount(): Int = checkNotNull(amount) { "Log event has no amount" }

private fun EventRecord.name(): String = checkNotNull(name) { "Log event has no name" }

private fun EventRecord.from(): Int = checkNotNull(from) { "Log event has no from" }

private fun EventRecord.to(): Int = checkNotNull(to) { "Log event has no to" }

private val DECODERS: Map<LogEventKind, (EventRecord) -> PlayEvent> = mapOf(
    LogEventKind.DAMAGE to { r -> PlayEvent.Damage(r.amount()) },
    LogEventKind.HEALED to { r -> PlayEvent.Healed(r.amount()) },
    LogEventKind.TEMPORARY_HIT_POINTS to { r -> PlayEvent.TemporaryHitPointsGained(r.amount()) },
    LogEventKind.CONDITION_ADDED to { r -> PlayEvent.ConditionAdded(r.name()) },
    LogEventKind.CONDITION_REMOVED to { r -> PlayEvent.ConditionRemoved(r.name()) },
    LogEventKind.EXHAUSTION_CHANGED to { r -> PlayEvent.ExhaustionChanged(r.from(), r.to()) },
    LogEventKind.CONCENTRATION_STARTED to { r -> PlayEvent.ConcentrationStarted(r.name) },
    LogEventKind.CONCENTRATION_STOPPED to { _ -> PlayEvent.ConcentrationStopped },
    LogEventKind.FEATURE_USED to { r -> PlayEvent.FeatureUsed(r.name()) },
    LogEventKind.FEATURE_RESTORED to { r -> PlayEvent.FeatureRestored(r.name()) },
    LogEventKind.SLOT_SPENT to { r -> PlayEvent.SlotSpent(r.amount()) },
    LogEventKind.SLOT_RESTORED to { r -> PlayEvent.SlotRestored(r.amount()) },
    LogEventKind.ITEM_USED to { r -> PlayEvent.ItemUsed(r.name(), r.amount) },
    LogEventKind.ITEM_COUNT_CHANGED to { r -> PlayEvent.ItemCountChanged(r.name(), r.from(), r.to()) },
    LogEventKind.SHORT_REST to { r -> PlayEvent.ShortRested(r.from(), r.amount()) },
    LogEventKind.LONG_REST to { _ -> PlayEvent.LongRested },
    LogEventKind.COMBAT_STARTED to { _ -> PlayEvent.CombatStarted },
    LogEventKind.TURN_STARTED to { r -> PlayEvent.TurnStarted(r.amount()) },
    LogEventKind.COMBAT_ENDED to { _ -> PlayEvent.CombatEnded },
    LogEventKind.MOVED to { r -> PlayEvent.Moved(r.from(), r.to()) },
    LogEventKind.TURN_SLOT_USED to { r -> PlayEvent.TurnSlotChanged(TurnSlot.valueOf(r.name()), true) },
    LogEventKind.TURN_SLOT_CLEARED to { r -> PlayEvent.TurnSlotChanged(TurnSlot.valueOf(r.name()), false) },
)

internal fun PlaySnapshot.toJson(): String = json.encodeToString(
    SnapshotRecord(
        damageTaken = playState.damageTaken,
        temporaryHitPoints = playState.temporaryHitPoints,
        conditions = playState.conditions.map { it.name },
        exhaustionLevel = playState.exhaustionLevel,
        concentrating = playState.concentration != null,
        concentrationLabel = playState.concentration?.label,
        spentUses = playState.spentUses.mapKeys { it.key.toString() },
        combat = playState.combat?.let { CombatRecord(it.round, it.actionUsed, it.bonusUsed, it.reactionUsed, it.feetMoved) },
        spentSlots = playState.spentSlots.mapKeys { it.key.toString() },
        spentHitDice = playState.spentHitDice,
        session = playState.session,
        itemCounts = itemCounts.mapKeys { it.key.toString() },
    ),
)

internal fun snapshot(encoded: String): PlaySnapshot {
    val r = json.decodeFromString<SnapshotRecord>(encoded)
    return PlaySnapshot(
        playState = PlayState(
            damageTaken = r.damageTaken,
            temporaryHitPoints = r.temporaryHitPoints,
            conditions = r.conditions.map { Condition.valueOf(it) }.toSet(),
            exhaustionLevel = r.exhaustionLevel,
            concentration = if (r.concentrating) Concentration(r.concentrationLabel) else null,
            spentUses = r.spentUses.mapKeys { Uuid.parse(it.key) },
            combat = r.combat?.let { Combat(it.round, it.action, it.bonus, it.reaction, it.feetMoved) },
            spentSlots = r.spentSlots.mapKeys { it.key.toInt() },
            spentHitDice = r.spentHitDice,
            session = r.session,
        ),
        itemCounts = r.itemCounts.mapKeys { Uuid.parse(it.key) },
    )
}

internal fun Log_entry.toDomain() = LogEntry(
    id = Uuid.parse(id),
    at = at,
    round = round?.toInt(),
    event = event(event_kind, event_json),
    snapshot = snapshot_json?.let { snapshot(it) },
    session = session.toInt(),
    buildVersion = build_version.toInt(),
)
