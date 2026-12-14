package com.dndstats.usecases

import com.dndstats.domain.AbilityScore
import com.dndstats.domain.AbilityScores
import com.dndstats.domain.ActionCost
import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Dice
import com.dndstats.domain.Die
import com.dndstats.domain.Feature
import com.dndstats.domain.Healing
import com.dndstats.domain.Item
import com.dndstats.domain.Level
import com.dndstats.domain.LogEntry
import com.dndstats.domain.Name
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Recharge
import com.dndstats.domain.Species
import com.dndstats.domain.Timestamp
import com.dndstats.domain.UsesFormula
import com.dndstats.usecases.features.FeatureInput
import com.dndstats.usecases.items.ItemInput
import io.mockk.CapturingSlot
import io.mockk.every
import io.mockk.slot
import kotlin.uuid.Uuid

val ariaForPlay =
    Character(
        CharacterDetails(
            Name("Aria"),
            Species("Human"),
            CharacterClass.PALADIN,
            Level(1),
            AbilityScores(AbilityScore(15), AbilityScore(8), AbilityScore(13), AbilityScore(10), AbilityScore(12), AbilityScore(14))
        )
    )

class Saved(private val character: CapturingSlot<Character>, private val entry: CapturingSlot<LogEntry>) {
    operator fun invoke(): Character = character.captured

    val event: PlayEvent get() = entry.captured.event

    val logEntry: LogEntry get() = entry.captured
}

fun CharacterStore.capturingUpdates(id: Uuid, character: Character): Saved {
    val saved = slot<Character>()
    val entry = slot<LogEntry>()
    every { get(id) } returns character
    every { update(id, capture(saved)) } answers {
        assertInTransaction("update")
        true
    }
    every { record(id, capture(saved), capture(entry)) } answers {
        assertInTransaction("record")
        true
    }
    return Saved(saved, entry)
}

val fixedClock = Clock { 1_700_000_000_000 }

val actionSurgeInput =
    FeatureInput("Action Surge", ActionCostOption.FREE, UsesOption.FIXED, 2, AbilityOption.CHARISMA, RechargeOption.SHORT_REST)

val actionSurge = Feature(
    Uuid.parse("00000000-0000-0000-0000-0000000000a5"),
    Name("Action Surge"),
    ActionCost.FREE,
    UsesFormula.Fixed(2),
    Recharge.SHORT_REST,
)

val potionInput = ItemInput("Potion of healing", 2, ActionCostOption.ACTION, 2, 4, 2)

val potion = Item(
    Uuid.parse("00000000-0000-0000-0000-0000000000b1"),
    Name("Potion of healing"),
    ActionCost.ACTION,
    Healing(Dice(2, Die.D4), 2),
)

fun logEntry(event: PlayEvent, before: Character, after: Character = before, at: Long = 0) = LogEntry(
    id = Uuid.random(),
    at = Timestamp(at),
    round = after.playState.combat?.round,
    event = event,
    snapshot = before.playState,
    session = after.playState.session,
    buildVersion = after.buildVersion,
)
