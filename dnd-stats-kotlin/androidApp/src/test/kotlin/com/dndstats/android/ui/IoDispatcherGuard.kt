package com.dndstats.android.ui

import com.dndstats.domain.Character
import com.dndstats.domain.LogEntry
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.StoredCharacter
import kotlinx.coroutines.CoroutineDispatcher
import kotlin.coroutines.CoroutineContext
import kotlin.uuid.Uuid

class IoDispatcherGuard(delegate: CoroutineDispatcher) {
    private val onIo = ThreadLocal.withInitial { false }
    private val _violations = mutableListOf<String>()
    val violations: List<String> get() = _violations

    val dispatcher: CoroutineDispatcher = object : CoroutineDispatcher() {
        override fun dispatch(context: CoroutineContext, block: Runnable) {
            delegate.dispatch(
                context,
                Runnable {
                    onIo.set(true)
                    try {
                        block.run()
                    } finally {
                        onIo.set(false)
                    }
                }
            )
        }
    }

    fun guard(store: CharacterStore): CharacterStore = object : CharacterStore {
        override fun save(character: Character): Uuid = check("save") { store.save(character) }
        override fun get(id: Uuid): Character? = check("get") { store.get(id) }
        override fun getAll(): List<StoredCharacter> = check("getAll") { store.getAll() }
        override fun delete(id: Uuid): Boolean = check("delete") { store.delete(id) }
        override fun update(id: Uuid, character: Character): Boolean = check("update") { store.update(id, character) }
        override fun record(id: Uuid, character: Character, entry: LogEntry): Boolean =
            check("record") { store.record(id, character, entry) }
        override fun log(id: Uuid): List<LogEntry> = check("log") { store.log(id) }
        override fun undo(id: Uuid, character: Character, entryId: Uuid): Boolean =
            check("undo") { store.undo(id, character, entryId) }
        override fun <R> atomically(block: () -> R): R = check("atomically") { store.atomically(block) }
    }

    private fun <T> check(operation: String, block: () -> T): T {
        if (!onIo.get()) _violations.add(operation)
        return block()
    }
}
