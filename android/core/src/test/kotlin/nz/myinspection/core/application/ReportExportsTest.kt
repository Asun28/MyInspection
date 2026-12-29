package nz.myinspection.core.application

import app.cash.sqldelight.db.SqlDriver
import java.io.*
import kotlin.test.*
import nz.myinspection.core.application.ReportExportOutcome.*
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.finalize.*
import nz.myinspection.core.media.ContentHash
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.Audience.*
import nz.myinspection.core.report.pdf.PdfExportQuality
import nz.myinspection.core.report.pdf.PdfExportQuality.*

/** ReportExports on real SQLite and real files. In place of a PDF, the writer prints what it got and the bytes of each photo. */
class ReportExportsTest {
    private lateinit var data: DataFixture
    private lateinit var ready: FinalizeTestFixtures.ReadyInspection
    private lateinit var fingerprint: String
    @BeforeTest fun setUp() {
        data = DataFixture(); ready = FinalizeTestFixtures.buildMinimalCompleteInspection(data.db, Uuid7Generator())
        photo("shown", private = 0); photo("hidden", private = 1)
    }
    @AfterTest fun tearDown() = data.close()

    private fun photo(id: String, private: Long, source: String = "CAMERA", hashed: String = "bytes of $id") {
        data.db.photoQueries.insert(id, null, ready.roomInstanceId, "photos/p/i/$id.jpg", ContentHash.sha256Hex(hashed.toByteArray()), null, source, private, 1, 1)
        File(data.root, "media/photos/p/i/$id.jpg").apply { parentFile.mkdirs() }.writeText("bytes of $id")
    }
    private fun finalize() { FinalizeInspectionUseCase(data.db, { CompletenessResult(emptyList(), emptyList()) }).finalize(ready.inspectionId) }
    private fun export(audience: Audience = TENANT, quality: PdfExportQuality = LOW, id: String = ready.inspectionId, during: () -> Unit = {}) =
        data.assembly.reportExports(data.root, File(data.root, "media")) { content, asked, openPhoto, out ->
            during(); fingerprint = content.semanticFingerprint
            val photos = content.rooms.flatMap { room -> room.photos + room.items.flatMap { it.photos } }.map { photo -> openPhoto(photo.id).use { String(it.readBytes()) } }
            out.write("%PDF-${content.audience} $asked ${content.origin} $photos".toByteArray())
        }.exportPdf(id, audience, quality)
    private val unused: () -> Unit = { fail("the PDF writer ran") }
    private fun reports() = File(data.root, "reports").walk().filter { it.isFile }.map { it.readText() }.toSet()

    @Test fun `an export makes one verified file for each audience and quality, and the same export again gives the stored one`() {
        for (id in listOf(ready.inspectionId, "no-such-inspection")) assertEquals(NotFinalized, export(id = id, during = unused))
        finalize()
        val made = assertIs<Made>(export()).artifact
        assertEquals(fingerprint, made.semanticFingerprint, "the receipt is of the content that the writer got")
        assertEquals(made.sha256, assertIs<AlreadyThere>(export(during = unused)).artifact.sha256)
        assertIs<Made>(export(LANDLORD, HIGH))
        assertEquals(setOf("%PDF-TENANT LOW NATIVE [bytes of shown]", "%PDF-LANDLORD HIGH NATIVE [bytes of shown]"), reports())
        SupplementChainService(data.db).addSupplement(ready.inspectionId, "a later note")
        val later = assertIs<Made>(export()).artifact
        assertEquals(fingerprint, later.semanticFingerprint)
        assertNotEquals(made.relPath, later.relPath)
        assertTrue(File(data.root, made.relPath).isFile && File(data.root, later.relPath).delete())
        assertEquals(TakenByEarlier, export(during = unused), "the stored file is gone")
        assertIs<Made>(export(quality = MEDIUM))
        data.assembly.retire()
        assertIs<AlreadyThere>(export(quality = MEDIUM, during = unused))
        assertEquals(Unavailable, export(quality = HIGH))
    }

    @Test fun `an imported inspection prints as an import`() {
        finalize()
        data.db.reportInterchangeQueries.insertImportReceipt(ready.inspectionId, "a".repeat(64), 1, "DOCX-EXTRACT-1", "b".repeat(64), "2026-09-08", "{}", "c".repeat(64), 1)
        assertIs<Made>(export())
        assertEquals(setOf("%PDF-TENANT LOW LEGACY_DOCX_IMPORT [bytes of shown]"), reports())
    }

    @Test fun `rows that give no report are damaged rows, and any other failure is thrown`() {
        finalize()
        assertIs<Made>(export())
        File(data.root, "reports").walk().first { it.isFile }.run { assertTrue(delete() && mkdir()) }
        assertFailsWith<IllegalStateException>("a folder in place of the report") { export(during = unused) }
        // The projection refuses a photo time of zero. The reader refuses a missing item text, then a changed rating, then a missing property.
        for (damage in listOf("UPDATE photo SET created_at = 0", "DELETE FROM check_item_def", "UPDATE inspection_item SET status = 'FAIR'", "DELETE FROM property")) {
            data.execute(damage)
            assertEquals(RowsDamaged, export(during = unused), damage)
        }
        // On Android a failed query is a RuntimeException too.
        val failing = java.lang.reflect.Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SqlDriver::class.java)) { _, _, _ -> throw UnsupportedOperationException() } as SqlDriver
        val assembly = ApplicationAssembly.assemble(emptyList(), { nz.myinspection.core.db.MyInspectionDatabase(failing) }, data.assembly.clock, data.assembly.ids) as AssemblyResult.Ready
        assertFailsWith<UnsupportedOperationException> { assembly.assembly.reportExports(data.root, data.root) { _, _, _, _ -> }.exportPdf("id", TENANT, LOW) }
    }

    @Test fun `a full disk is named, for the file and for the receipt, and another failure of the writer is thrown`() {
        finalize()
        assertEquals(NoSpace, export { throw IOException("write failed: ENOSPC (No space left on device)") })
        assertFailsWith<IOException> { export { throw IOException("write failed: EIO (I/O error)") } }
        data.execute("CREATE TRIGGER full BEFORE INSERT ON report_export_receipt BEGIN SELECT RAISE(FAIL, 'database or disk is full'); END")
        assertEquals(NoSpace, export())
    }

    @Test fun `a new report names a missing photo, and a stored report needs none`() {
        data.execute("UPDATE photo SET privacy_flag = 0, inspection_item_id = '${ready.itemId}', rel_path = 'photos/none/../p/i/hidden.jpg' WHERE id = 'hidden'")
        finalize()
        assertIs<Made>(export())
        assertEquals(setOf("%PDF-TENANT LOW NATIVE [bytes of shown, bytes of hidden]"), reports())
        assertTrue(File(data.root, "media/photos/p/i/hidden.jpg").renameTo(File(data.root, "hidden.jpg")))
        // First the item photo has no file, then both photos are outside of the media folder, then only the room photo is.
        for ((change, missing) in listOf("'photos/p/i/hidden.jpg' WHERE id = 'hidden'" to listOf("1.1.01"),
            "'../hidden.jpg'" to listOf("1.R.01", "1.1.01"), "'photos/p/i/shown.jpg' WHERE id = 'hidden'" to listOf("1.R.01"))) {
            data.execute("UPDATE photo SET rel_path = $change")
            assertEquals(missing, assertIs<PhotosMissing>(export(LANDLORD, during = unused), change).references)
        }
        assertIs<AlreadyThere>(export(during = unused))
        assertEquals(1, reports().size)
    }

    @Test fun `a new report names each camera photo whose file changed, compares no imported photo, and an earlier report stays usable`() {
        photo("taken", private = 0); photo("import", private = 0, "IMPORTED", hashed = "the source file")
        finalize()
        assertIs<Made>(export())
        val before = reports()
        fun write(id: String, text: String) = File(data.root, "media/photos/p/i/$id.jpg").writeText(text)
        for (id in listOf("shown", "taken", "hidden")) write(id, "BYTES of $id") // of the same size, and the private one is not in the report
        assertEquals(listOf("1.R.03", "1.R.04"), assertIs<PhotosChanged>(export(LANDLORD, during = unused)).references)
        assertIs<AlreadyThere>(export(during = unused))
        assertEquals(before, reports())
        assertTrue(File(data.root, "media/photos/p/i/taken.jpg").delete())
        assertEquals(listOf("1.R.04"), assertIs<PhotosMissing>(export(LANDLORD, during = unused)).references, "a missing photo comes first")
        write("taken", "bytes of taken")
        assertEquals(listOf("1.R.03"), assertIs<PhotosChanged>(export(LANDLORD, during = unused)).references)
        write("shown", "bytes of shown")
        assertIs<Made>(export(LANDLORD))
    }
}
