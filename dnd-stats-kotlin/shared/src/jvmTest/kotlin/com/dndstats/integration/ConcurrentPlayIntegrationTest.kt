package com.dndstats.integration

import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.gateways.SqlDelightCharacterStore
import com.dndstats.gateways.createJvmSqliteDriver
import com.dndstats.gateways.db.DndStatsDatabase
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.items.AddItem
import com.dndstats.usecases.items.AdjustItemCount
import com.dndstats.usecases.items.ItemInput
import com.dndstats.usecases.log.GetLog
import com.dndstats.usecases.sheet.GetCharacterSheet
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.uuid.Uuid

class ConcurrentPlayIntegrationTest {

    @TempDir
    lateinit var tempDir: File

    @Test
    fun `parallel play actions on the in-memory store lose no updates`() {
        assertNoLostUpdates(InMemoryCharacterStore())
    }

    @Test
    fun `parallel play actions on the SQLDelight store lose no updates`() {
        val driver = createJvmSqliteDriver("jdbc:sqlite:${File(tempDir, "dnd_stats.db").absolutePath}")
        DndStatsDatabase.Schema.create(driver)
        driver.use { assertNoLostUpdates(SqlDelightCharacterStore(it)) }
    }

    private fun assertNoLostUpdates(store: CharacterStore) {
        val (characterId, itemId) = characterWithEmptyItem(store)
        val adjust = AdjustItemCount(store)
        val threads = 4
        val perThread = 25
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(threads)
        repeat(threads) {
            pool.execute {
                start.await()
                repeat(perThread) { adjust.execute(AdjustItemCount.Input(characterId, itemId, 1)) }
            }
        }
        start.countDown()
        pool.shutdown()
        pool.awaitTermination(30, TimeUnit.SECONDS)

        val sheet = GetCharacterSheet(store).execute(GetCharacterSheet.Input(characterId))
        assertIs<GetCharacterSheet.Output.Found>(sheet)
        assertEquals(threads * perThread, sheet.sheet.items.single().count)
        val log = assertIs<GetLog.Output.Found>(GetLog(store).execute(GetLog.Input(characterId)))
        assertEquals(threads * perThread, log.sessions.sumOf { it.lines.size })
    }

    private fun characterWithEmptyItem(store: CharacterStore): Pair<Uuid, Uuid> {
        val scores = CharacterInput.AbilityScoreInput(15, 13, 14, 10, 12, 8)
        val input = CharacterInput("Aria", "Human", ClassOption.PALADIN, 1, scores)
        val characterId = assertIs<CreateCharacter.Output.Created>(CreateCharacter(store).execute(CreateCharacter.Input(input))).id
        val item = ItemInput("Arrow", 0, null, null, 4, 0)
        val itemId = assertIs<AddItem.Output.Added>(AddItem(store).execute(AddItem.Input(characterId, item))).itemId
        return characterId to itemId
    }
}
