package com.madovygabor.maturimate.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.madovygabor.maturimate.database.content.ContentDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The content database is built from the `.sq` files (a fresh file) and, on an installed file, upgraded with the
 * `.sqm` files. Both are written by hand; this test keeps them in step: version 3 (a fresh file with the columns of
 * `3.sqm` taken away again) migrated to the current version must have the columns a fresh file has, in the same order
 * (pack merges use `SELECT *`, so the order matters).
 */
class ContentSchemaMigrationTest {

    /** One entry per table: its columns in order as `name type notnull default pk`, and its indexes. */
    private fun shapeOf(driver: JdbcSqliteDriver): Map<String, String> {
        val tables = mutableListOf<String>()
        driver.executeQuery(
            null, "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name",
            { c -> while (c.next().value) tables += c.getString(0)!!; QueryResult.Unit }, 0,
        )
        val shape = linkedMapOf<String, String>()
        for (table in tables) {
            val columns = mutableListOf<String>()
            driver.executeQuery(
                null, "PRAGMA table_info($table)",
                { c ->
                    while (c.next().value) {
                        columns += "${c.getString(1)} ${c.getString(2)} ${c.getLong(3)} ${c.getString(4)} ${c.getLong(5)}"
                    }
                    QueryResult.Unit
                }, 0,
            )
            shape[table] = columns.joinToString("; ")
        }
        driver.executeQuery(
            null, "SELECT name FROM sqlite_master WHERE type = 'index' AND name NOT LIKE 'sqlite_%' ORDER BY name",
            { c -> while (c.next().value) shape["index ${c.getString(0)}"] = "index"; QueryResult.Unit }, 0,
        )
        return shape
    }

    private fun freshDriver(): JdbcSqliteDriver {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn())
        ContentDatabase.Schema.create(driver)
        return driver
    }

    /** A version 3 database: the current schema without the two columns `3.sqm` adds. */
    private fun versionThree(): JdbcSqliteDriver {
        val driver = freshDriver()
        driver.execute(null, "ALTER TABLE learning_unit DROP COLUMN group_title", 0)
        driver.execute(null, "ALTER TABLE task_option DROP COLUMN is_true", 0)
        return driver
    }

    @Test
    fun currentVersionIsFour() {
        assertEquals(4L, ContentDatabase.Schema.version)
    }

    @Test
    fun versionThreeMigratesToTheSchemaOfAFreshFile() {
        val fresh = shapeOf(freshDriver())
        val old = versionThree()
        val before = shapeOf(old)
        assertTrue(!before.getValue("learning_unit").contains("group_title"), "the v3 stand-in has no group_title")
        ContentDatabase.Schema.migrate(old, 3, ContentDatabase.Schema.version)
        val migrated = shapeOf(old)
        assertEquals(fresh.keys, migrated.keys, "tables and indexes")
        for ((name, shape) in fresh) assertEquals(shape, migrated[name], "$name after migrating from version 3")
    }

    @Test
    fun migratedRowsKeepTheirValuesAndGetNullForTheNewColumns() {
        val old = versionThree()
        old.execute(null, "INSERT INTO subject (subject_id, code, name_hu, name_sk, track) VALUES (1, 'S', 'a', 'b', 'HU')", 0)
        old.execute(null, "INSERT INTO topic (topic_id, subject_id, title, order_index, is_published) VALUES (1, 1, 'T', 1, 1)", 0)
        old.execute(
            null,
            "INSERT INTO learning_unit (learning_unit_id, topic_id, unit_type, title, estimated_minutes, sort_order, is_published, created_at) " +
                "VALUES (10, 1, 'SUMMARY', 'Lecke', 3, 1, 1, 0)",
            0,
        )
        ContentDatabase.Schema.migrate(old, 3, ContentDatabase.Schema.version)
        val group = old.executeQuery(
            null, "SELECT group_title FROM learning_unit WHERE learning_unit_id = 10",
            { c -> c.next(); QueryResult.Value(c.getString(0)) }, 0,
        ).value
        assertEquals(null, group)
    }

    @Test
    fun isTrueAcceptsOnlyZeroOneOrNull() {
        for (driver in listOf(freshDriver(), versionThree().also { ContentDatabase.Schema.migrate(it, 3, ContentDatabase.Schema.version) })) {
            driver.execute(null, "INSERT INTO subject (subject_id, code, name_hu, name_sk, track) VALUES (1, 'S', 'a', 'b', 'HU')", 0)
            driver.execute(null, "INSERT INTO topic (topic_id, subject_id, title, order_index) VALUES (1, 1, 'T', 1)", 0)
            driver.execute(null, "INSERT INTO task_format (task_format_id, code, name, answer_mode) VALUES (1, 'TRUE_FALSE', 'TF', 'CHOICE')", 0)
            driver.execute(null, "INSERT INTO task (task_id, topic_id, task_format_id, question_text, created_at) VALUES (1, 1, 1, 'q', 0)", 0)
            driver.execute(null, "INSERT INTO task_option (option_id, task_id, option_label, option_text, is_true) VALUES (1, 1, 'I', 'igaz', 1)", 0)
            driver.execute(null, "INSERT INTO task_option (option_id, task_id, option_label, option_text) VALUES (2, 1, 'H', 'hamis')", 0)
            assertFailsWith<Exception> {
                driver.execute(null, "INSERT INTO task_option (option_id, task_id, option_label, option_text, is_true) VALUES (3, 1, 'X', 'x', 2)", 0)
            }
        }
    }
}
