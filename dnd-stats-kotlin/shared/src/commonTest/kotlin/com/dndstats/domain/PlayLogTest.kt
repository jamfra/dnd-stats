package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class PlayLogTest {

    private fun entry(session: Int, buildVersion: Int) =
        LogEntry(Uuid.random(), Timestamp(0), null, PlayEvent.CombatStarted, null, session, buildVersion)

    @Test
    fun `an entry seals earlier entries from an older session or build`() {
        val next = entry(session = 2, buildVersion = 3)

        assertTrue(next.sealsEntryAt(session = 1, buildVersion = 3))
        assertTrue(next.sealsEntryAt(session = 2, buildVersion = 2))
        assertTrue(entry(session = 1, buildVersion = 3).isSealedBy(next))
    }

    @Test
    fun `an entry leaves entries from the same session and build undoable`() {
        val entry = entry(session = 2, buildVersion = 3)

        assertFalse(entry.sealsEntryAt(session = 2, buildVersion = 3))
        assertFalse(entry.isSealedBy(entry(session = 2, buildVersion = 3)))
    }

    private val aria = Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.FIGHTER, Level(1)))

    private fun damage(snapshot: PlayState?) =
        LogEntry(Uuid.random(), Timestamp(0), null, PlayEvent.Damage(HitPointAmount(3)), snapshot, 1, 0)

    @Test
    fun `undo restores the snapshot of the last undoable entry`() {
        val entry = damage(aria.playState)

        assertEquals(Undo.Undone(aria, entry), aria.takeDamage(HitPointAmount(3)).undo(listOf(entry)))
    }

    @Test
    fun `nothing is undone for an empty log, a sealed entry or an older session`() {
        val hurt = aria.takeDamage(HitPointAmount(3))

        assertEquals(Undo.NothingToUndo, hurt.undo(emptyList()))
        assertEquals(Undo.NothingToUndo, hurt.undo(listOf(damage(snapshot = null))))
        assertEquals(Undo.NothingToUndo, hurt.longRest().character.undo(listOf(damage(aria.playState))))
    }
}
