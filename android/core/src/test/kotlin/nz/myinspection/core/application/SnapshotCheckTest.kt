package nz.myinspection.core.application

import app.cash.sqldelight.db.SqlDriver
import java.io.File
import kotlin.test.*
import nz.myinspection.core.db.*

class SnapshotCheckTest {
    private lateinit var data: DataFixture
    @BeforeTest fun setUp() {
        data = DataFixture(); data.photo(1, "jpeg")
        data.db.run { tenancyQueries.insert("t", propertyQueries.selectActive().executeAsOne().id, 1, null, "a tenant", null, null, 1, 1) }
    }
    @AfterTest fun tearDown() = data.close()

    /** A snapshot whose driver runs [before] on each file that it opens and [after] on each opened database. */
    private fun snapshot(before: (File) -> Unit = {}, after: (SqlDriver) -> Unit = {}) =
        data.assembly.takeSnapshot(data.files.run { AppDataFiles(database, mediaRoot, staging) { before(it); open(it).also(after) } })
    private fun deleteAll(vararg tables: String) = tables.forEach { data.execute("DELETE FROM $it") }

    @Test fun `a copy with fewer properties, tenancies, inspections or templates than the live database is refused`() {
        assertIs<DataSnapshot.Ready>(snapshot())
        for (table in listOf("property", "tenancy", "inspection", "template_version"))
            assertEquals(DataSnapshot.DamagedDatabase, snapshot { it.execute(null, "UPDATE $table SET deleted_at = 1", 0) }, table)
    }

    @Test fun `a new database in the place of the copy is refused, also if it has a template`() {
        deleteAll("photo", "room_instance", "inspection", "tenancy")
        assertIs<DataSnapshot.Ready>(snapshot(), "a property without media")
        for (templates in 0..1) assertEquals(DataSnapshot.DamagedDatabase, snapshot(before = { if (it.length() > 0) it.delete() }) { driver ->
            repeat(templates) { DbTestFixtures.insertTemplateVersion(MyInspectionDatabase(driver), Uuid7Generator()) }
        }, "templates: $templates")
    }

    @Test fun `a live database without a template and a property gives a snapshot, and one that lacks a table does not`() {
        deleteAll("photo", "room_instance", "inspection", "tenancy", "property", "template_version")
        assertIs<DataSnapshot.Ready>(snapshot(), "the app could not install its templates")
        for (table in listOf("notice_delivery_correction", "tenancy", "photo")) {
            data.execute("DROP TABLE $table")
            assertEquals(DataSnapshot.DamagedDatabase, snapshot(), table)
        }
    }

    @Test fun `a full disk that stops the check is not called damage`() {
        assertEquals(DataSnapshot.Failed, data.assembly.takeSnapshot(data.files.run { AppDataFiles(database, mediaRoot, staging, ::openOnFullDisk) }))
    }
}
