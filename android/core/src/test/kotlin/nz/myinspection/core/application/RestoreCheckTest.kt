package nz.myinspection.core.application

import app.cash.sqldelight.db.*
import java.io.*
import kotlin.test.*
import nz.myinspection.core.db.*
import nz.myinspection.core.report.content.ReportContent
import nz.myinspection.core.report.exporting.*
import nz.myinspection.core.report.html.ReportHtmlFixtures
import nz.myinspection.core.report.pdf.PdfExportQuality.HIGH

/** The swap with SQLite files. Windows refuses to rename an open file, so there each rename also shows that the check closed the database. */
class RestoreCheckTest {
    private lateinit var phone: SwapFixture
    private lateinit var old: DataFixture
    private lateinit var backup: DataFixture
    private lateinit var photo: String
    private val synced = mutableSetOf<File>(); private var free = Long.MAX_VALUE
    @BeforeTest fun setUp() {
        phone = SwapFixture(); old = DataFixture(); backup = DataFixture()
        old.photo(1, "old jpeg"); photo = backup.photo(1, "new jpeg"); backup.photo(2, "new jpeg 2")
        File(old.files.database.path).copyTo(phone.database); old.files.mediaRoot.copyRecursively(phone.media)
        for (side in SIDE_FILES) File(phone.database.path + side).writeText("of the old database")
    }
    @AfterTest fun tearDown() { old.close(); backup.close(); phone.close() }

    /** The backup of an older app, unpacked into the staging folder. */
    private fun unpack(): File = phone.staging.also { folder ->
        val copy = File(backup.files.database.path).copyTo(File(folder, "myinspection.db")); backup.files.mediaRoot.copyRecursively(File(folder, "media"))
        openAsTheApp(copy).use { for (sql in listOf("DROP TABLE notice_delivery_correction", "PRAGMA user_version = 7")) it.execute(null, sql, 0) }
        File("${copy.path}-journal").delete()
    }
    private fun swap(media: File = phone.media, open: (File) -> SqlDriver = ::openAsTheApp) = RestoreSwap(phone.database, media, phone.journal, listOf(phone.staging), { free }, { synced += it }, open)
    private fun ask(answer: RestoreRequest = RestoreRequest.STANDS) = assertEquals(answer, StagingFolder.claim(phone.staging)!!.use { swap().request(it) })
    private fun version(file: File) = RandomAccessFile(file, "r").use { it.seek(60); it.readInt() }.toLong()
    private fun RestoreSwap.ends() = phone.start(::run) to end
    private fun live() = phone.root.walk().filter { it.isFile && "no_backup" !in it.path }.associate { it.relativeTo(phone.root).path to it.readBytes().toList() }

    @Test fun `the database and the photos of a backup replace the old ones, and an older schema is migrated`() {
        assertEquals(7, version(File(unpack(), "myinspection.db"))); free = 0; ask(RestoreRequest.LOW_STORAGE); free = Long.MAX_VALUE; ask()
        assertEquals(RecoveryStatus.COMPLETED to RestoreEnd.RESTORED, swap().ends()); assertEquals(MyInspectionDatabase.Schema.version, version(phone.database), "the swap migrated it")
        assertTrue(synced.containsAll(listOf(phone.database.parentFile, phone.media.parentFile, phone.journal)), "$synced")
        assertEquals(DatabaseCheck.Complete(2, 0, 2, 2), checkRestored(phone.database, phone.media, ::openAsTheApp))
        openAsTheApp(phone.database).use { assertContains(MyInspectionDatabase(it).photoQueries.selectActiveAssetPaths().executeAsList(), photo) }
        assertEquals(listOf("new jpeg", "new jpeg 2"), phone.media.walk().filter { it.isFile }.map { it.readText() }.sorted().toList())
    }

    @Test fun `data that does not pass the check in the live place gives every old byte back`() {
        val before = live()
        val changes = listOf<Pair<String, (File) -> Unit>>("a photo is gone" to { File(it, "media/$photo").delete() }, "one file more" to { File(it, "media/x.jpg").writeText("x") },
            "a damaged page" to { File(it, "myinspection.db").run { writeBytes(readBytes().also { all -> all.fill(1, 4096, 8192) }) } }, "no database" to { File(it, "myinspection.db").writeText("") },
            "a newer app" to { RandomAccessFile(File(it, "myinspection.db"), "rw").use { file -> file.seek(60); file.writeInt(99) } })
        for ((case, change) in changes) {
            change(unpack()); ask()
            assertEquals(RecoveryStatus.COMPLETED to RestoreEnd.NOT_RESTORED, swap().ends(), case); assertEquals(before, live(), case)
        }
        val unreadable = object : File(phone.media.path) { override fun listFiles(): Array<File>? = null }; unpack(); ask()
        val inner = object : File(phone.media, "photos") { override fun listFiles(): Array<File>? = null }; val nested = object : File(phone.media.path) { override fun listFiles() = arrayOf<File>(inner) }
        assertTrue(inner.isDirectory)
        for (folder in listOf(unreadable, nested, File(phone.root, "none"))) assertEquals(DatabaseCheck.NotChecked, checkRestored(phone.database, folder, ::openAsTheApp))
        assertEquals(RecoveryStatus.COMPLETED to RestoreEnd.NOT_RESTORED, swap(unreadable).ends()); assertEquals(before, live(), "photos that cannot be listed")
    }

    @Test fun `a process that ends in the check leaves the old data, and nothing beside the live database`() {
        val before = live(); val folders = mutableListOf<File>(); unpack(); ask()
        val dies = swap { file -> folders += file.parentFile; openAsTheApp(file).also { if (file == phone.database) { it.close(); throw ProcessEnd() } } }
        assertNull(phone.start(dies::run)); assertEquals(listOf(phone.run, phone.database.parentFile), folders, "the temporary database lies in the folder of the swap")
        File(phone.run, "schema1.db").writeText("what a killed check leaves"); phone.write(File(phone.staging, "x"), "a leftover")
        assertEquals(RecoveryStatus.COMPLETED to RestoreEnd.NOT_RESTORED, swap { fail("it checks once") }.ends()); assertEquals(before, live()); assertEquals(emptyMap(), phone.texts(phone.journal.parentFile))
    }

    private fun publish(assembly: ApplicationAssembly, pdf: String, content: ReportContent = ReportHtmlFixtures.content()) = ReportPublisher(assembly, File(phone.root, "files")).publish(content, HIGH) { it.write(pdf.toByteArray()) }
    /** Each row of each table, with every value. */
    private fun rows(database: File) = openAsTheApp(database).use { driver -> driver.names("SELECT name FROM sqlite_master WHERE type = 'table'").associateWith { table ->
        val row = driver.names("SELECT name FROM pragma_table_info('$table')").joinToString(" || ',' || ") { "quote(\"$it\")" }
        driver.names("SELECT $row FROM $table").sorted()
    } }
    private fun SqlDriver.names(sql: String) = executeQuery(null, sql, { rows -> QueryResult.Value(buildList { while (rows.next().value) add(rows.getString(0)!!) }) }, 0).value

    @Test fun `a restore deletes the report receipts and no other row or file, so a report can be made again`() {
        assertIs<VerifiedReportArtifact>(publish(backup.assembly, "%PDF-0", ReportHtmlFixtures.content(provenance = ReportHtmlFixtures.provenance())), "the content before a change")
        val pdf = File(phone.root, "files/" + assertIs<VerifiedReportArtifact>(publish(backup.assembly, "%PDF-a")).relPath)
        val sha = "a".repeat(64); backup.execute("INSERT INTO report_export_receipt VALUES ('html', 'i', 'TENANT', 'NONE', 'reports/i.html', 'hash', 1, 1, 'HTML')")
        backup.execute("INSERT INTO report_import_receipt VALUES ('i', '$sha', 1, 'X-1', '$sha', '2026-03-01', '{}', '$sha', 1)")
        for (row in listOf("verified_backup_receipt VALUES ('b', 'k', 'd', 'o', NULL, 1, 1, 'full', NULL, NULL)", "verified_backup_receipt_entry VALUES ('b', '$photo', 'hash', 1)",
            "local_asset_state VALUES ('$photo', 'hash', 1, 'PRESENT', 1, 'reason')")) backup.execute("INSERT INTO $row")
        val before = rows(File(backup.files.database.path)); val receipts = before.getValue("report_export_receipt")
        assertEquals(listOf(1, 3), listOf(receipts.count { '#' in it }, receipts.size), "the earlier receipt that stays as proof, the PDF and the HTML receipt"); pdf.writeText("%PDF-changed")
        // The first sync after the rename to RESTORED sees what counts then. Without its journal the file must hold the deletion, and Windows moves it only if no connection is open.
        val expected = before + ("report_export_receipt" to emptyList()); val atEnd = File(phone.root, "at-end.db"); var seen: Map<String, List<String>>? = null; unpack(); ask()
        val restore = RestoreSwap(phone.database, phone.media, phone.journal, listOf(phone.staging), { free }, {
            if (seen == null && File(phone.journal, "RESTORED").exists()) {
                assertEquals(0, SIDE_FILES.sumOf { side -> File(phone.database.path + side).length() }, "no side file holds a change")
                assertTrue(phone.database.renameTo(atEnd)); seen = rows(atEnd); assertTrue(atEnd.renameTo(phone.database))
            }
        }, ::openAsTheApp)
        assertEquals(RecoveryStatus.COMPLETED to RestoreEnd.RESTORED, restore.ends()); assertEquals(expected, seen, "at the rename to RESTORED")
        assertEquals(RecoveryStatus.COMPLETED to RestoreEnd.RESTORED, swap { fail("it runs once") }.ends())
        assertEquals(expected, rows(phone.database), "the next start"); assertEquals("%PDF-changed", pdf.readText())
        openAsTheApp(phone.database).use { driver ->
            val assembly = assertIs<AssemblyResult.Ready>(ApplicationAssembly.assemble(emptyList(), { MyInspectionDatabase(driver) }, ClockMs { 9 }, Uuid7Generator())).assembly
            assertIs<VerifiedReportArtifact>(publish(assembly, "%PDF-b")); assertEquals("%PDF-b", pdf.readText())
        }
        assertEquals(1, rows(phone.database)["report_export_receipt"]?.size, "the receipt of the new report")
    }

    @Test fun `a deletion of the report receipts that fails or ends the process gives every old byte back`() {
        val before = live()
        for (atClose in listOf(false, true)) for (failure in listOf(IOException(), ProcessEnd())) {
            var opened = 0; unpack(); ask()
            val first = swap { file -> openAsTheApp(file).let { if (file != phone.database || ++opened < 2) it else object : SqlDriver by it {
                override fun execute(identifier: Int?, sql: String, parameters: Int, binders: (SqlPreparedStatement.() -> Unit)?) = if (atClose) it.execute(identifier, sql, parameters, binders) else throw failure
                override fun close() { it.close(); if (atClose) { File(file.path + "-journal").writeText("of a deletion that was cut"); throw failure } }
            } } }
            val ended = first.ends(); if (failure is IOException) assertEquals(before, live(), "the same start goes back")
            assertEquals(if (failure is ProcessEnd) null to null else RecoveryStatus.COMPLETED to RestoreEnd.NOT_RESTORED, ended); assertEquals(2, opened, "the check, then the deletion")
            assertEquals(RecoveryStatus.COMPLETED to RestoreEnd.NOT_RESTORED, swap { fail("it runs once") }.ends()); assertEquals(before, live())
        }
    }
}
