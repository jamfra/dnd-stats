package com.dndstats.gateways

import android.content.Context
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.dndstats.gateways.db.DndStatsDatabase
import com.dndstats.usecases.CharacterStore

const val DATABASE_NAME = "dnd_stats.db"

fun createAndroidCharacterStore(context: Context, databaseName: String? = DATABASE_NAME): CharacterStore =
    SqlDelightCharacterStore(AndroidSqliteDriver(DndStatsDatabase.Schema, context, databaseName))
