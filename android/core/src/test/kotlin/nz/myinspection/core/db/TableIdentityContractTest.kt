package nz.myinspection.core.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Issue #601: each table of MyInspectionDatabase against the inventory in docs/DATABASE-DESIGN.md, section
 * "Table identity contract". The schema shows key shape and lifecycle columns, not a UUID version.
 */
class TableIdentityContractTest {
    private data class Contract(val key: String, val primaryKey: List<String>, val lifecycle: Boolean)

    private val entity = Contract("generated", listOf("id"), true)
    private val receipt = entity.copy(lifecycle = false)
    private val id = "id TEXT NOT NULL PRIMARY KEY"

    @Test fun `the generated schema matches the inventory of DATABASE-DESIGN`() {
        val rows = inventory(Files.readString(Path.of("../../docs/DATABASE-DESIGN.md")))
        val found = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { driver ->
            MyInspectionDatabase.Schema.create(driver)
            violations(driver, rows)
        }
        assertEquals(emptyList(), found)
        assertEquals(mapOf("generated" to 18, "inherited" to 2, "path" to 1, "composite" to 1), rows.groupingBy { it.second.key }.eachCount())
        assertEquals(listOf("notice_delivery_correction", "report_export_receipt", "verified_backup_receipt", "inspection_photo_policy", "report_import_receipt",
            "local_asset_state", "verified_backup_receipt_entry"), rows.filter { !it.second.lifecycle }.map { it.first })
    }

    @Test fun `generated keys with and without lifecycle columns and inherited, path and composite keys without them pass`() {
        for ((contract, columns) in listOf(
            entity to "$id, updated_at INTEGER NOT NULL, deleted_at INTEGER",
            receipt to "$id, exported_at INTEGER NOT NULL, revoked_at INTEGER",
            Contract("inherited", listOf("inspection_id"), false) to "inspection_id TEXT NOT NULL PRIMARY KEY, created_at INTEGER",
            Contract("path", listOf("rel_path"), false) to "rel_path TEXT NOT NULL PRIMARY KEY, changed_at INTEGER",
            Contract("composite", listOf("receipt_id", "rel_path"), false) to "receipt_id TEXT NOT NULL, rel_path TEXT NOT NULL, PRIMARY KEY (receipt_id, rel_path)",
        )) assertEquals(emptyList(), table(contract, columns), columns)
    }

    @Test fun `each lifecycle column fails on its own when it is missing or misdeclared`() {
        for ((contract, columns, expected) in listOf(
            Triple(entity, "$id, deleted_at INTEGER", "t: updated_at is null, expected INTEGER NOT NULL"),
            Triple(entity, "$id, updated_at INTEGER NOT NULL", "t: deleted_at is null, expected INTEGER"),
            Triple(entity, "$id, updated_at INTEGER, deleted_at INTEGER", "t: updated_at is INTEGER, expected INTEGER NOT NULL"),
            Triple(entity, "$id, updated_at INTEGER NOT NULL, deleted_at TEXT", "t: deleted_at is TEXT, expected INTEGER"),
            Triple(receipt, "$id, deleted_at INTEGER", "t: deleted_at is INTEGER, expected null"),
        )) assertEquals(listOf(expected), table(contract, columns), columns)
    }

    @Test fun `a table with no row, a row with no table, a table listed twice and each wrong key fail`() {
        assertEquals(listOf("extra: no inventory row", "gone: no table"), fixture(listOf("gone" to receipt), "extra ($id)"))
        assertEquals(listOf("t: 2 inventory rows"), fixture(listOf("t" to receipt, "t" to receipt), "t ($id)"))
        assertEquals(listOf("t: 2 inventory rows"), fixture(listOf("t" to entity, "t" to receipt), "t ($id)"))
        val path = "rel_path TEXT NOT NULL PRIMARY KEY"
        for ((contract, columns, expected) in listOf(
            Triple(Contract("composite", listOf("id", "x"), false), "id TEXT NOT NULL, n TEXT NOT NULL, PRIMARY KEY (id, n)", "t: primary key [id, n]"),
            Triple(receipt, "id INTEGER PRIMARY KEY", "t: key id is INTEGER"),
            Triple(receipt.copy(primaryKey = listOf("rel_path")), path, "t: a generated key cannot be [rel_path]"),
            Triple(Contract("path", listOf("id"), false), id, "t: a path key cannot be [id]"),
            Triple(Contract("composite", listOf("rel_path"), false), path, "t: a composite key cannot be [rel_path]"),
        )) assertEquals(listOf(expected), table(contract, columns), columns)
    }

    private fun table(contract: Contract, columns: String) = fixture(listOf("t" to contract), "t ($columns)")

    private fun fixture(rows: List<Pair<String, Contract>>, vararg tables: String): List<String> =
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { driver ->
            tables.forEach { driver.execute(null, "CREATE TABLE $it", 0) }
            violations(driver, rows)
        }

    /** A row this pattern does not read adds no table, so the schema check reports its tables as unlisted. */
    private fun inventory(doc: String): List<Pair<String, Contract>> {
        val names = """`\w+`(?:, `\w+`)*"""
        val row = Regex("""\| (generated|inherited|path|composite) \| ($names) \| (yes|no) \| ($names) \|""")
        return doc.substringAfter("\n### Table identity contract\n", "").substringBefore("\n#").lines()
            .mapNotNull { row.matchEntire(it)?.destructured }
            .flatMap { (key, pk, lifecycle, tables) ->
                val contract = Contract(key, pk.split(", ").map { it.trim('`') }, lifecycle == "yes")
                tables.split(", ").map { it.trim('`') to contract }
            }
    }

    private fun violations(driver: JdbcSqliteDriver, rows: List<Pair<String, Contract>>): List<String> {
        val inventory = rows.toMap()
        val sql = "SELECT m.name, c.name, c.type || iif(c.\"notnull\", ' NOT NULL', ''), c.pk " +
            "FROM sqlite_master m JOIN pragma_table_info(m.name) c WHERE m.type = 'table' ORDER BY m.name, c.cid"
        val schema = driver.executeQuery(null, sql, { c ->
            QueryResult.Value(buildList { while (c.next().value) add(List(4) { c.getString(it)!! }) })
        }, 0).value.groupBy { it[0] }
        return buildList {
            (schema.keys - inventory.keys).forEach { add("$it: no inventory row") }
            (inventory.keys - schema.keys).forEach { add("$it: no table") }
            rows.groupingBy { it.first }.eachCount().filterValues { it > 1 }.forEach { (table, n) -> add("$table: $n inventory rows") }
            for ((table, contract) in inventory) {
                val columns = schema[table]?.associate { it[1] to it[2] } ?: continue
                val pk = schema.getValue(table).filter { it[3] != "0" }.sortedBy { it[3].toInt() }.map { it[1] }
                if (pk != contract.primaryKey) add("$table: primary key $pk")
                pk.filter { columns[it] != "TEXT NOT NULL" }.forEach { add("$table: key $it is ${columns[it]}") }
                val shapeOk = (contract.key == "generated") == (pk == listOf("id")) && (contract.key == "composite") == (pk.size > 1)
                if (!shapeOk) add("$table: a ${contract.key} key cannot be $pk")
                for ((name, type) in listOf("updated_at" to "INTEGER NOT NULL", "deleted_at" to "INTEGER")) {
                    val expected = type.takeIf { contract.lifecycle }
                    if (columns[name] != expected) add("$table: $name is ${columns[name]}, expected $expected")
                }
            }
        }
    }
}
