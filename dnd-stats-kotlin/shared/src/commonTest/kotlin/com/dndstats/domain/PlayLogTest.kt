package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class PlayLogTest {

    private fun entry(session: Int, buildVersion: Int) =
        LogEntry(Uuid.random(), 0, null, PlayEvent.CombatStarted, null, session, buildVersion)

    @Test
    fun `an entry seals earlier entries from an older session or build`() {
        val next = entry(session = 2, buildVersion = 3)

        assertTrue(next.seals(session = 1, buildVersion = 3))
        assertTrue(next.seals(session = 2, buildVersion = 2))
    }

    @Test
    fun `an entry leaves entries from the same session and build undoable`() {
        assertFalse(entry(session = 2, buildVersion = 3).seals(session = 2, buildVersion = 3))
    }
}
