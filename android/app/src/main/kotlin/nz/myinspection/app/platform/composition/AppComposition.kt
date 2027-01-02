package nz.myinspection.app.platform.composition

import android.content.Context
import nz.myinspection.app.export.pdf.PdfReportWriter
import nz.myinspection.app.feature.backup.BackupRun
import nz.myinspection.app.feature.restore.*
import nz.myinspection.app.media.PhotoDirectoryDurability
import nz.myinspection.app.media.PhotoRuntimeStorage
import nz.myinspection.app.platform.AndroidAppStorageEnvironment
import nz.myinspection.core.application.*
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.SystemClockMs
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.history.PhotoReadable

/** The narrow commands and catalog that screens get; no database, driver, context, asset manager, file or path. */
class AppServices internal constructor(
    val roomSaver: RoomSaver, val finalizer: InspectionFinalizer, val templates: TemplateCatalog,
    val drafts: Drafts,
    val history: History,
    val photoRun: PhotoRun,
    val properties: Properties,
    val captureReads: CaptureReads,
    val reportExports: ReportExports,
    val backupRun: BackupRun,
    val backupStatus: BackupStatus,
    val restoreRun: RestoreRun,
    /** Null if this start ended no restore. */
    val restoreNotice: RestoreNotice?,
)

sealed interface CompositionResult {
    /** [photoCleanup] is for the cleanup worker: a run takes the media root, so [services] does not hold it. */
    class Ready internal constructor(val services: AppServices, internal val photoCleanup: PhotoCleanup) : CompositionResult
    /** Recovery task [task] did not complete; the database stays closed. */
    data class Maintenance(val task: String) : CompositionResult
}

/** The app composition root: one assembly on the app database file that photo cleanup also uses. */
object AppComposition {
    /** The registered startup recovery tasks, in run order. Later cards add their tasks here. */
    private fun startupRecovery(app: Context): List<StartupRecoveryTask> = listOf(RestoreSwapTask {
        restoreSwap(AndroidAppStorageEnvironment(app), app.getDatabasePath(PhotoRuntimeStorage.DATABASE_NAME), PhotoRuntimeStorage.from(app).mediaRoot,
            PhotoDirectoryDurability::sync) { file -> appDatabaseDriver(app, file.path) }
    })

    fun compose(context: Context, recovery: List<StartupRecoveryTask> = startupRecovery(context.applicationContext)): CompositionResult {
        val app = context.applicationContext
        return closingOnFailure({ appDatabaseDriver(app, PhotoRuntimeStorage.DATABASE_NAME) }) { driver ->
            compose(recovery, { MyInspectionDatabase(driver()) }, AssetTemplateSource(app.assets),
                PhotoRuntimeStorage.from(app).photoReadable(),
                { it.reportExports(app.filesDir, PhotoRuntimeStorage.from(app).mediaRoot, PdfReportWriter.of(app.assets)) },
                { backupRun(app, it, app.getDatabasePath(PhotoRuntimeStorage.DATABASE_NAME)) },
                { restoreRun(app, it, app.getDatabasePath(PhotoRuntimeStorage.DATABASE_NAME)) }) {
                restoreNotice(recovery, RestoreMark.from(app))
            }
        }
    }

    private var kept: CompositionResult.Ready? = null

    /** The one composition of the process, so it has one Undo window. Maintenance is not kept: the next call composes again.
     * Before the first Ready it deletes the copies of originals that an import of an earlier process left: see [PhotoRuntimeStorage.clearImportCopies]. */
    fun forProcess(context: Context): CompositionResult = forProcess({ PhotoRuntimeStorage.from(context).clearImportCopies() }) { compose(context) }

    internal fun forProcess(beforeReady: () -> Unit, compose: () -> CompositionResult): CompositionResult =
        synchronized(this) { kept ?: compose().also { if (it is CompositionResult.Ready) { beforeReady(); kept = it } } }

    internal fun compose(recovery: List<StartupRecoveryTask>, openDatabase: () -> MyInspectionDatabase,
                         assets: TemplateAssetSource, readable: PhotoReadable,
                         exports: (ApplicationAssembly) -> ReportExports, backup: (ApplicationAssembly) -> BackupRun,
                         restore: (ApplicationAssembly) -> RestoreRun, notice: () -> RestoreNotice? = { null }): CompositionResult =
        when (val result = ApplicationAssembly.assemble(recovery, openDatabase, SystemClockMs, Uuid7Generator())) {
            is AssemblyResult.Maintenance -> CompositionResult.Maintenance(result.task)
            is AssemblyResult.Ready -> with(result.assembly) {
                CompositionResult.Ready(AppServices(roomSaver(), finalizer(), templates(assets),
                    drafts(),
                    history(readable),
                    photoRun(),
                    properties(),
                    captureReads(),
                    exports(this),
                    backup(this),
                    backupStatus(),
                    restore(this), notice(),
                ), photoCleanup())
            }
        }
}
