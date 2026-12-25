package nz.myinspection.core.application

import java.io.File
import kotlin.test.*
import nz.myinspection.core.application.ReportExportOutcome.*
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.finalize.*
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

    private fun photo(id: String, private: Long) {
        data.db.photoQueries.insert(id, null, ready.roomInstanceId, "photos/p/i/$id.jpg", id, null, "CAMERA", private, 1, 1)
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
        assertEquals(TakenByEarlier, export(during = unused))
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
}
