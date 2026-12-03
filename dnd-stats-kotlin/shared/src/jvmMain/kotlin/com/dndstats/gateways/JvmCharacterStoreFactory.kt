package com.dndstats.gateways

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dndstats.gateways.db.DndStatsDatabase
import com.dndstats.usecases.CharacterStore
import java.io.File
import java.util.Properties

fun createJvmCharacterStore(databasePath: String): CharacterStore {
    File(databasePath).absoluteFile.parentFile?.mkdirs()
    val driver = JdbcSqliteDriver("jdbc:sqlite:$databasePath", foreignKeysEnabled(), DndStatsDatabase.Schema)
    return SqlDelightCharacterStore(driver)
}

fun createJvmSqliteDriver(url: String): JdbcSqliteDriver = JdbcSqliteDriver(url, foreignKeysEnabled())

private fun foreignKeysEnabled() = Properties().apply { put("foreign_keys", "true") }
