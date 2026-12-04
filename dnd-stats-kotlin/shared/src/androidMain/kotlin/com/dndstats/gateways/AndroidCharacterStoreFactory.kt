package com.dndstats.gateways

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.dndstats.domain.Character
import com.dndstats.gateways.db.DndStatsDatabase
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.StoredCharacter
import kotlin.uuid.Uuid

const val DATABASE_NAME = "dnd_stats.db"

fun createAndroidCharacterStore(context: Context, databaseName: String? = DATABASE_NAME): CharacterStore =
    LazyCharacterStore {
        SqlDelightCharacterStore(
            AndroidSqliteDriver(
                schema = DndStatsDatabase.Schema,
                context = context,
                name = databaseName,
                callback = object : AndroidSqliteDriver.Callback(DndStatsDatabase.Schema) {
                    override fun onConfigure(db: SupportSQLiteDatabase) {
                        super.onConfigure(db)
                        db.setForeignKeyConstraintsEnabled(true)
                    }
                },
            )
        )
    }

private class LazyCharacterStore(create: () -> CharacterStore) : CharacterStore {
    private val store by lazy(create)

    override fun save(character: Character): Uuid = store.save(character)
    override fun get(id: Uuid): Character? = store.get(id)
    override fun getAll(): List<StoredCharacter> = store.getAll()
    override fun delete(id: Uuid): Boolean = store.delete(id)
    override fun update(id: Uuid, character: Character): Boolean = store.update(id, character)
}
