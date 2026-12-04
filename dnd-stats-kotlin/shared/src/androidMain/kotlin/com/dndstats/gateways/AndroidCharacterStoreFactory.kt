package com.dndstats.gateways

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.dndstats.gateways.db.DndStatsDatabase
import com.dndstats.usecases.CharacterStore

const val DATABASE_NAME = "dnd_stats.db"

fun createAndroidCharacterStore(context: Context, databaseName: String? = DATABASE_NAME): CharacterStore =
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
