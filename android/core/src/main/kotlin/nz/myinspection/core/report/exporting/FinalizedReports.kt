package nz.myinspection.core.report.exporting

import nz.myinspection.core.canon.canonicalJson
import nz.myinspection.core.canon.sha256Hex
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.finalize.ChainVerification
import nz.myinspection.core.finalize.InspectionSnapshotAssembler
import nz.myinspection.core.finalize.SupplementChainService
import nz.myinspection.core.report.ReportSnapshot
import nz.myinspection.core.report.ReportSupplement
import nz.myinspection.core.report.content.LegacyImportProvenance

/** The report input of one finalized inspection. [provenance] is null for an inspection that no import made. */
internal class FinalizedReport(val snapshot: ReportSnapshot, val provenance: LegacyImportProvenance?)

/** Reads finalized inspections as report input. */
internal class FinalizedReports(private val db: MyInspectionDatabase) {
    /**
     * The report input of [inspectionId], read in one transaction, or null when no finalized inspection has this id.
     * Throws IllegalStateException when the rows no longer give the stored data_hash, or when the supplement chain is broken.
     */
    fun read(inspectionId: String): FinalizedReport? = db.transactionWithResult {
        val row = db.inspectionQueries.selectById(inspectionId).executeAsOneOrNull()?.takeIf { it.deleted_at == null }
        val finalizedAt = row?.finalized_at ?: return@transactionWithResult null
        val canonical = InspectionSnapshotAssembler.assemble(db, inspectionId, finalizedAt)
        check(sha256Hex(canonicalJson(canonical)) == row.data_hash) { "the rows of $inspectionId do not give its data_hash" }
        check(SupplementChainService(db).verifyChain(inspectionId) == ChainVerification.Valid) { "broken supplement chain: $inspectionId" }
        val supplements = db.supplementQueries.selectByInspection(inspectionId).executeAsList()
            .mapIndexed { i, supplement -> ReportSupplement("S${i + 1}", supplement.text) }
        val provenance = db.reportInterchangeQueries.selectImportReceiptByInspection(inspectionId).executeAsOneOrNull()?.let {
            LegacyImportProvenance(it.source_sha256, it.manifest_sha256, it.mapping_sha256, it.extractor_version, it.source_date)
        }
        val rooms = ReportRooms(db).of(inspectionId, row.template_version_id)
        FinalizedReport(ReportSnapshot(canonical, tenancyReference = null, rooms, ReportWording.glossary(row.type), supplements), provenance)
    }
}
