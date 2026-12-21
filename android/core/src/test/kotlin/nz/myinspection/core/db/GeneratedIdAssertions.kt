package nz.myinspection.core.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * Issue #601: each `id` of each of [tables] is a canonical lowercase UUID with version 7 and the RFC 9562 variant.
 * A table with no row fails, so a writer that the test did not reach cannot pass.
 */
internal fun assertUuidV7Ids(driver: SqlDriver, vararg tables: String) {
    for (table in tables) {
        val ids = driver.executeQuery(null, "SELECT id FROM $table", { c ->
            QueryResult.Value(buildList { while (c.next().value) add(c.getString(0)!!) })
        }, 0).value
        assertNotEquals(emptyList(), ids, "$table: no row")
        for (id in ids) {
            val uuid = runCatching { UUID.fromString(id) }.getOrNull()
            assertEquals(Triple(id, 7, 2), uuid?.let { Triple(it.toString(), it.version(), it.variant()) }, "$table: $id is not a UUIDv7")
        }
    }
}

/** Issue #601, key class inherited: the one inspection row has [inspectionId], and each of [tables] has one row keyed by it. */
internal fun assertInheritedIds(driver: SqlDriver, inspectionId: String, vararg tables: String) {
    for ((table, key) in listOf("inspection" to "id") + tables.map { it to "inspection_id" }) {
        val keys = driver.executeQuery(null, "SELECT $key FROM $table", { c ->
            QueryResult.Value(buildList { while (c.next().value) add(c.getString(0)!!) })
        }, 0).value
        assertEquals(listOf(inspectionId), keys, "$table.$key is not the id of the one inspection")
    }
}
