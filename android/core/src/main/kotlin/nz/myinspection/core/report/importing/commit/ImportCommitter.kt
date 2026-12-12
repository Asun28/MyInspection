package nz.myinspection.core.report.importing.commit

import java.io.File
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.SystemClockMs
import nz.myinspection.core.db.Uuid7Generator

/** The result of one commit: the new draft, or the live code that refused the plan. */
sealed interface ImportCommitOutcome {
    data class Committed(val inspectionId: String) : ImportCommitOutcome
    data class Rejected(val reason: ImportLiveRejection) : ImportCommitOutcome
}

/** Commits a reviewed plan: recovery, a live recheck, every photo staged, then one draft transaction. */
class ImportCommitter internal constructor(
    private val db: MyInspectionDatabase, private val uuid: Uuid7Generator, clock: ClockMs, mediaRoot: File, markerDir: File, durableRoot: File,
    encoder: ImportPhotoEncoder, publisher: ImportPhotoPublisher, private val afterStage: () -> Unit, beforeReceipt: () -> Unit,
) {
    constructor(db: MyInspectionDatabase, mediaRoot: File, markerDir: File, durableRoot: File, encoder: ImportPhotoEncoder, publisher: ImportPhotoPublisher) :
        this(db, Uuid7Generator(), SystemClockMs, mediaRoot, markerDir, durableRoot, encoder, publisher, {}, {})

    fun recover(): ImportRecoveryResult = TODO()

    fun commit(plan: ImportCommitPlan, imageBytes: (String) -> ByteArray?): ImportCommitOutcome = TODO()
}
