package nz.myinspection.core.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Literal SQLite vectors for the v7 -> v8 schema: the corrections of a recorded notice delivery. */
class SchemaV8Test {
    @Test fun `migration 7 keeps every notice row and adds the correction contract`() {
        val file = Files.createTempFile("schema-v7-", ".db")
        try {
            Files.copy(Path.of("src/main/sqldelight/databases/7.db"), file, StandardCopyOption.REPLACE_EXISTING)
            JdbcSqliteDriver("jdbc:sqlite:$file").use { assertContract(it) { MyInspectionDatabase.Schema.migrate(it, 7, 8) } }
        } finally {
            Files.delete(file)
        }
    }

    @Test fun `fresh v8 holds the correction contract`() {
        assertEquals(8L, MyInspectionDatabase.Schema.version)
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { MyInspectionDatabase.Schema.create(it); assertContract(it) {} }
    }

    private fun assertContract(driver: JdbcSqliteDriver, migrate: () -> Unit) {
        val db = MyInspectionDatabase(driver)
        fun notices() = listOf("sent", "other", "unsent", "deleted").map { db.noticeQueries.selectById(it).executeAsOne() }
        for (row in listOf("'sent','i','text',10,99,'SMS',20,30,'first',21,NULL", "'unsent','i','text',10,99,NULL,NULL,30,'made',10,NULL",
            "'other','i','text',10,99,'SMS',20,30,'first',21,NULL", "'deleted','i','text',10,99,'SMS',20,30,'first',21,22")) driver.execute(null, "INSERT INTO notice VALUES ($row)", 0)
        val before = notices()
        migrate()
        val q = db.noticeDeliveryCorrectionQueries
        assertEquals(0L, driver.executeQuery(null, "SELECT count(*) FROM notice_delivery_correction", { it.next(); QueryResult.Value(it.getLong(0)) }, 0).value)
        for (id in listOf("unsent", "deleted", "unknown")) assertEquals(0L, q.insert("x", "EMAIL", 15, 40, "s", 50, id).value, id)
        assertEquals(1L, q.insert("c2", "EMAIL", 15, 40, "second", 50, "sent").value)
        assertEquals(1L, q.insert("c1", "LETTER", 16, 41, "third", 49, "sent").value) // The clock went back.
        assertEquals(1L, q.insert("o1", "SMS", 17, 42, "other", 51, "other").value)
        assertFailsWith<Exception> { q.insert("c3", "FAX", 15, 40, "s", 60, "sent") }
        for (no in listOf(0, 2)) assertFailsWith<Exception>("$no") { driver.execute(null, "INSERT INTO notice_delivery_correction VALUES ('c4','sent',$no,'SMS',15,40,'s',60)", 0) }
        assertEquals(listOf(Notice_delivery_correction("c2", "sent", 1, "EMAIL", 15, 40, "second", 50),
            Notice_delivery_correction("c1", "sent", 2, "LETTER", 16, 41, "third", 49)), q.selectByNotice("sent").executeAsList())
        assertEquals(listOf(Notice_delivery_correction("o1", "other", 1, "SMS", 17, 42, "other", 51)), q.selectByNotice("other").executeAsList())
        assertEquals(before, notices())
    }
}
