package com.dndstats.usecases

import io.mockk.every
import io.mockk.mockk
import java.util.Collections
import java.util.IdentityHashMap

private val openTransactions: MutableMap<CharacterStore, Int> = Collections.synchronizedMap(IdentityHashMap())

fun mockStore(): CharacterStore = mockk<CharacterStore>().also { store ->
    every { store.atomically<Any?>(any()) } answers {
        openTransactions[store] = (openTransactions[store] ?: 0) + 1
        try {
            firstArg<() -> Any?>().invoke()
        } finally {
            openTransactions[store] = openTransactions.getValue(store) - 1
        }
    }
}

fun CharacterStore.assertInTransaction(operation: String) =
    check((openTransactions[this] ?: 0) > 0) { "$operation ran outside a store transaction" }
