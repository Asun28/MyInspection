package nz.myinspection.core.report.importing.commit

import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.SystemClockMs
import nz.myinspection.core.db.Uuid7Generator

internal data class ImportDraftIds(val inspectionId: String, val photoIds: List<String>)

internal class ImportLiveRejected(val code: ImportLiveRejection) : IllegalStateException(code.name)

/** RED stub: writes nothing. */
internal class ImportDraftWriter(
    db: MyInspectionDatabase,
    uuid: Uuid7Generator = Uuid7Generator(),
    clock: ClockMs = SystemClockMs,
    beforeReceipt: () -> Unit = {},
) {
    fun write(plan: ImportCommitPlan, ids: ImportDraftIds) = Unit
}
