package com.dndstats.gateways

import com.dndstats.domain.Character
import com.dndstats.domain.LogEntry
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.StoredCharacter
import kotlin.uuid.Uuid

class InMemoryCharacterStore : CharacterStore {
    private val characters: MutableMap<Uuid, Character> = LinkedHashMap()
    private val logs: MutableMap<Uuid, List<LogEntry>> = HashMap()

    override fun save(character: Character): Uuid = atomically {
        val id = Uuid.random()
        characters[id] = character
        id
    }

    override fun get(id: Uuid): Character? = atomically { characters[id] }

    override fun getAll(): List<StoredCharacter> = atomically {
        characters.map { (id, character) -> StoredCharacter(id, character) }
    }

    override fun delete(id: Uuid): Boolean = atomically {
        logs.remove(id)
        characters.remove(id) != null
    }

    override fun update(id: Uuid, character: Character): Boolean = atomically {
        if (characters.containsKey(id)) {
            characters[id] = character
            true
        } else {
            false
        }
    }

    override fun record(id: Uuid, character: Character, entry: LogEntry): Boolean = atomically {
        val updated = update(id, character)
        if (updated) logs[id] = log(id).map { it.sealedBefore(entry) } + entry
        updated
    }

    override fun log(id: Uuid): List<LogEntry> = atomically { logs[id].orEmpty() }

    override fun undo(id: Uuid, character: Character, entryId: Uuid): Boolean = atomically {
        val updated = log(id).any { it.id == entryId } && update(id, character)
        if (updated) logs[id] = log(id).filterNot { it.id == entryId }
        updated
    }

    override fun <R> atomically(block: () -> R): R = locked(this, block)
}

internal fun LogEntry.sealedBefore(next: LogEntry): LogEntry =
    if (session < next.session || buildVersion < next.buildVersion) copy(snapshot = null) else this
