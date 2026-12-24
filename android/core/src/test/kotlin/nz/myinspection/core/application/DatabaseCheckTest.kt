package nz.myinspection.core.application

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.util.Properties
import kotlin.test.*
import nz.myinspection.core.db.*

/** Creates the schema in a new file and migrates an older one. The journal mode of the app keeps an empty journal file. */
internal fun openAsTheApp(file: File): SqlDriver =
    JdbcSqliteDriver("jdbc:sqlite:${file.path}", Properties().apply { setProperty("journal_mode", "TRUNCATE") }, MyInspectionDatabase.Schema)

class DatabaseCheckTest {
    private lateinit var data: DataFixture
    private lateinit var photo: String
    @BeforeTest fun setUp() {
        data = DataFixture(); photo = data.photo(1, "jpeg")
        data.db.run { tenancyQueries.insert("t", propertyQueries.selectActive().executeAsOne().id, 1, null, "a tenant", null, null, 1, 1) }
    }
    @AfterTest fun tearDown() = data.close()

    /** Checks a copy of the live database after [change] and [damage] on it, beside the files [paths]. */
    private fun check(vararg change: String, paths: Set<String> = setOf(photo), open: (File) -> SqlDriver = ::openAsTheApp, damage: (File) -> Unit = {}): DatabaseCheck {
        val copy = File(data.files.database.path).copyTo(File(data.root, "check/copy.db"), overwrite = true)
        JdbcSqliteDriver("jdbc:sqlite:${copy.path}").use { driver -> change.forEach { driver.execute(null, it, 0) } }
        damage(copy)
        return checkDatabase(copy, paths, open).also { assertEquals(listOf("copy.db"), copy.parentFile.list()!!.toList()) }
    }

    @Test fun `a complete database gives its numbers, and an older one is migrated first`() {
        val both = setOf(photo, data.photo(2, "jpeg"))
        val numbers = DatabaseCheck.Complete(properties = 2, tenancies = 1, inspections = 2, templates = 2)
        assertEquals(numbers, check(paths = both))
        assertEquals(numbers, check("DROP TABLE notice_delivery_correction", "PRAGMA user_version = 7", paths = both))
        assertEquals(numbers, check("ALTER TABLE photo DROP COLUMN exif_time_ms", "ALTER TABLE photo ADD COLUMN exif_time_ms INTEGER", "ANALYZE", paths = both),
            "columns in another order, and the statistics of SQLite")
        val noTemplate = "UPDATE template_version SET deleted_at = 1"
        assertEquals(numbers.copy(templates = 0), check(noTemplate, paths = both))
        assertEquals(numbers.copy(templates = 0, properties = 0), check(noTemplate, "UPDATE property SET deleted_at = 1", paths = both))
    }

    @Test fun `a database that lacks a part of the schema or has another part is refused`() {
        val dropColumn = "ALTER TABLE photo DROP COLUMN item_stable_id"
        for (change in listOf(listOf("DROP TABLE notice_delivery_correction"), listOf("DROP INDEX idx_photo_active"), listOf(dropColumn),
            listOf(dropColumn, "ALTER TABLE photo ADD COLUMN item_stable_id BLOB"),
            listOf(dropColumn, "ALTER TABLE photo ADD COLUMN item_stable_id TEXT NOT NULL DEFAULT ''"),
            listOf("CREATE TRIGGER t AFTER INSERT ON property BEGIN DELETE FROM photo; END"),
            listOf("DROP INDEX idx_photo_active", "CREATE TRIGGER idx_photo_active AFTER INSERT ON photo BEGIN DELETE FROM photo; END")))
            assertEquals(DatabaseCheck.Incomplete, check(*change.toTypedArray()), "$change")
    }

    @Test fun `a newer or damaged database and other files than its rows name are refused`() {
        var opened = 0
        val counted = { file: File -> opened++; openAsTheApp(file) }
        assertEquals(DatabaseCheck.NewerApp, check("PRAGMA user_version = 9", open = counted))
        assertEquals(DatabaseCheck.Incomplete, check("PRAGMA user_version = -1", open = counted))
        assertEquals(DatabaseCheck.Incomplete, check(paths = emptySet(), open = counted, damage = { file ->
            file.delete()
            JdbcSqliteDriver("jdbc:sqlite:${file.path}").use { for (sql in listOf("CREATE TABLE t (id TEXT)", "DROP TABLE t")) it.execute(null, sql, 0) }
        }), "a database without tables and version")
        assertEquals(0, opened, "the driver opens nothing")
        for (paths in listOf(emptySet(), setOf(photo, "photos/p/i/x.jpg"))) assertEquals(DatabaseCheck.Incomplete, check(paths = paths))
        for (size in listOf(8, 8192)) assertEquals(DatabaseCheck.Incomplete, check(damage = { it.writeBytes(it.readBytes().copyOf(size)) }))
        assertEquals(DatabaseCheck.Incomplete, check(damage = { it.writeBytes(it.readBytes().apply { fill(0, size - 4096) }) }), "a page that no query of the check reads")
    }
}
