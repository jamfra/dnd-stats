package com.dndstats.usecases.log

import com.dndstats.domain.Character
import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.Name
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.longRest
import com.dndstats.domain.takeDamage
import com.dndstats.usecases.ariaForPlay
import com.dndstats.usecases.logEntry
import com.dndstats.usecases.mockStore
import io.mockk.every
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

class UndoLastEntryTest {

    private val store = mockStore()
    private val undoLastEntry = UndoLastEntry(store)
    private val id = Uuid.random()
    private val once = ariaForPlay.takeDamage(HitPointAmount(3))
    private val twice = once.takeDamage(HitPointAmount(2))
    private val first = logEntry(PlayEvent.Damage(HitPointAmount(3)), ariaForPlay, once)
    private val second = logEntry(PlayEvent.Damage(HitPointAmount(2)), once, twice)

    @Test
    fun `undo restores the play state from before the last entry, and can be repeated`() {
        val restored = mutableListOf<Character>()
        every { store.get(id) } returnsMany listOf(twice, once)
        every { store.log(id) } returnsMany listOf(listOf(first, second), listOf(first))
        every { store.undo(id, capture(restored), any()) } returns true

        assertEquals(UndoLastEntry.Output.Undone(LogEvent.Damage(2)), undoLastEntry.execute(UndoLastEntry.Input(id)))
        assertEquals(UndoLastEntry.Output.Undone(LogEvent.Damage(3)), undoLastEntry.execute(UndoLastEntry.Input(id)))

        assertEquals(listOf(once.playState, ariaForPlay.playState), restored.map { it.playState })
        verify { store.undo(id, any(), second.id) }
        verify { store.undo(id, any(), first.id) }
    }

    @Test
    fun `a long rest can be undone back into the previous session`() {
        val rested = once.longRest().character
        val captured = slot<Character>()
        every { store.get(id) } returns rested
        every { store.log(id) } returns listOf(first, logEntry(PlayEvent.LongRested, once, rested))
        every { store.undo(id, capture(captured), any()) } returns true

        assertEquals(UndoLastEntry.Output.Undone(LogEvent.LongRested), undoLastEntry.execute(UndoLastEntry.Input(id)))
        assertEquals(once.playState, captured.captured.playState)
    }

    @Test
    fun `nothing to undo when the log is empty, sealed, or behind a build edit`() {
        every { store.get(id) } returns ariaForPlay
        every { store.log(id) } returns emptyList()
        assertEquals(UndoLastEntry.Output.NothingToUndo, undoLastEntry.execute(UndoLastEntry.Input(id)))

        every { store.get(id) } returns once
        every { store.log(id) } returns listOf(first.copy(snapshot = null))
        assertEquals(UndoLastEntry.Output.NothingToUndo, undoLastEntry.execute(UndoLastEntry.Input(id)))

        every { store.get(id) } returns once.withDetails(once.details.copy(name = Name("Ari")))
        every { store.log(id) } returns listOf(first)
        assertEquals(UndoLastEntry.Output.NothingToUndo, undoLastEntry.execute(UndoLastEntry.Input(id)))

        verify(exactly = 0) { store.undo(any(), any(), any()) }
    }

    @Test
    fun `reports an unknown character`() {
        every { store.get(id) } returns null

        assertEquals(UndoLastEntry.Output.NotFound, undoLastEntry.execute(UndoLastEntry.Input(id)))
    }
}
