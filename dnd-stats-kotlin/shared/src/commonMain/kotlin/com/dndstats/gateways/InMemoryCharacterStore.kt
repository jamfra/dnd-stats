package com.dndstats.gateways

import com.dndstats.domain.Character
import com.dndstats.domain.LogEntry
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.StoredCharacter
import kotlin.uuid.Uuid

class InMemoryCharacterStore : CharacterStore {
    private val characters: MutableMap<Uuid, Character> = LinkedHashMap()
    private val logs: MutableMap<Uuid, List<LogEntry>> = HashMap()

    override fun save(character: Character): Uuid {
        val id = Uuid.random()
        characters[id] = character
        return id
    }

    override fun get(id: Uuid): Character? = characters[id]

    override fun getAll(): List<StoredCharacter> {
        return characters.map { (id, character) -> StoredCharacter(id, character) }
    }

    override fun delete(id: Uuid): Boolean {
        logs.remove(id)
        return characters.remove(id) != null
    }

    override fun update(id: Uuid, character: Character): Boolean {
        if (!characters.containsKey(id)) return false
        characters[id] = character
        return true
    }

    override fun record(id: Uuid, character: Character, entry: LogEntry): Boolean {
        if (!update(id, character)) return false
        logs[id] = log(id).map { it.sealedBefore(entry) } + entry
        return true
    }

    override fun log(id: Uuid): List<LogEntry> = logs[id].orEmpty()

    override fun undo(id: Uuid, character: Character, entryId: Uuid): Boolean {
        if (log(id).none { it.id == entryId } || !update(id, character)) return false
        logs[id] = log(id).filterNot { it.id == entryId }
        return true
    }
}

internal fun LogEntry.sealedBefore(next: LogEntry): LogEntry =
    if (session < next.session || buildVersion < next.buildVersion) copy(snapshot = null) else this
