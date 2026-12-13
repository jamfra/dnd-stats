package com.dndstats.usecases.log

import com.dndstats.domain.Condition
import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.Name
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.addCondition
import com.dndstats.domain.longRest
import com.dndstats.domain.startCombat
import com.dndstats.domain.takeDamage
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.logEntry
import com.dndstats.usecases.mockStore
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import kotlin.test.assertIs
import kotlin.uuid.Uuid

class GetLogTest {

    private val store = mockStore()
    private val getLog = GetLog(store)
    private val id = Uuid.random()

    @Test
    fun `lists entries newest first with the last one undoable`() {
        val fighting = ariaForPlay.startCombat()
        val hurt = fighting.takeDamage(HitPointAmount(4))
        val entries = listOf(
            logEntry(PlayEvent.CombatStarted, ariaForPlay, fighting, at = 1),
            logEntry(PlayEvent.Damage(HitPointAmount(4)), fighting, hurt, at = 2),
        )
        every { store.get(id) } returns hurt
        every { store.log(id) } returns entries

        val log = assertIs<GetLog.Output.Found>(getLog.execute(GetLog.Input(id)))

        val session = log.sessions.single()
        assertEquals(true, session.current)
        assertEquals(
            listOf(LogEvent.Damage(4), LogEvent.CombatStarted),
            session.lines.map { it.event },
        )
        assertEquals(listOf(1, 1), session.lines.map { it.round })
        assertEquals(entries.last().id, log.undoableEntryId)
    }

    @Test
    fun `a long rest starts a new session and can be undone, earlier entries cannot`() {
        val poisoned = ariaForPlay.addCondition(Condition.POISONED)
        val rested = poisoned.longRest().character
        val entries = listOf(
            logEntry(PlayEvent.ConditionAdded(Condition.POISONED), ariaForPlay, poisoned, at = 1),
            logEntry(PlayEvent.LongRested, poisoned, rested, at = 2),
        )
        every { store.get(id) } returns rested
        every { store.log(id) } returns entries

        val log = assertIs<GetLog.Output.Found>(getLog.execute(GetLog.Input(id)))

        assertEquals(listOf(2, 1), log.sessions.map { it.number })
        assertEquals(listOf(LogEvent.LongRested), log.sessions[0].lines.map { it.event })
        assertEquals(2L, log.sessions[1].endedAt)
        assertEquals(entries.last().id, log.undoableEntryId)
    }

    @Test
    fun `a build edit after the last entry blocks undo`() {
        val hurt = ariaForPlay.takeDamage(HitPointAmount(4))
        every { store.get(id) } returns hurt.withDetails(hurt.details.copy(name = Name("Ari")))
        every { store.log(id) } returns listOf(logEntry(PlayEvent.Damage(HitPointAmount(4)), ariaForPlay, hurt))

        assertNull(assertIs<GetLog.Output.Found>(getLog.execute(GetLog.Input(id))).undoableEntryId)
    }

    @Test
    fun `an empty log has nothing to undo and an unknown character is reported`() {
        every { store.get(id) } returns ariaForPlay
        every { store.log(id) } returns emptyList()
        assertEquals(GetLog.Output.Found(emptyList(), null), getLog.execute(GetLog.Input(id)))

        every { store.get(id) } returns null
        assertEquals(GetLog.Output.NotFound, getLog.execute(GetLog.Input(id)))
    }
}
