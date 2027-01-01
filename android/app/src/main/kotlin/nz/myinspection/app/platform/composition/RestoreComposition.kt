package nz.myinspection.app.platform.composition

import android.content.*
import android.os.Process
import app.cash.sqldelight.db.SqlDriver
import java.io.File
import kotlin.concurrent.thread
import nz.myinspection.app.MainActivity
import nz.myinspection.app.export.backup.AndroidDocuments
import nz.myinspection.app.feature.backup.OneRun
import nz.myinspection.app.feature.restore.*
import nz.myinspection.app.media.*
import nz.myinspection.app.platform.*
import nz.myinspection.core.application.*

/** How long a request waits for the writes of the app, a photo cleanup and a backup included. After it the user can ask again. */
private const val WAIT_FOR_WRITES_MS = 30_000L

/** The restore run of [assembly], which has [database] open. Nothing keeps the process for a check: if Android ends it, the next start deletes the unpacked files. */
internal fun restoreRun(app: Context, assembly: ApplicationAssembly, database: File): RestoreRun {
    val files = assembly.restoreFiles(AndroidAppStorageEnvironment(app), database, PhotoRuntimeStorage.from(app).mediaRoot, PhotoDirectoryDurability::sync) { file -> appDatabaseDriver(app, file.path) }
    return RestoreRun(AndroidDocuments(app.contentResolver), files, OneRun(::onThread) { it() }, ::onThread) {
        startAgain({ RestoreMark.from(app).set(); app.startActivity(Intent.makeRestartActivityTask(ComponentName(app, MainActivity::class.java))) }, end = ::endProcess)
    }
}

/** What the app says about the restore that a task of [recovery] ended in this start. */
internal fun restoreNotice(recovery: List<StartupRecoveryTask>, mark: RestoreMark, work: (() -> Unit) -> Unit = ::onThread): RestoreNotice? =
    recovery.filterIsInstance<RestoreSwapTask>().firstNotNullOfOrNull { it.ran }?.let { swap -> RestoreNotice.of(swap.end, swap.filesStay, mark, work) { swap.forgetEnd() } }

/** A thread that is no daemon, whichever thread starts it. */
private fun onThread(block: () -> Unit) = Thread(block, "restore").apply { isDaemon = false }.start()

/** The restore files of the app, in the folders that [restoreSwap] uses at the next start. */
internal fun ApplicationAssembly.restoreFiles(environment: AppStorageEnvironment, database: File, media: File, syncDirectory: (File) -> Unit, open: (File) -> SqlDriver): RestoreFiles {
    val staging = File(AppStoragePolicy(environment).location(SecureStorageNamespace.STAGING_METADATA).directory, "restore")
    return restoreFiles(restoreSwap(environment, database, media, syncDirectory, open), { StagingFolder.claim(staging) }, WAIT_FOR_WRITES_MS, { environment.usableBytes(checkNotNull(media.parentFile)) }, syncDirectory, open)
}

/** Asks Android to [open] the app again, and then runs [end] in each case, after [limitMs] at the latest. Android opens nothing if the user has left the app. */
internal fun startAgain(open: () -> Unit, limitMs: Long = 5_000, end: () -> Nothing): Nothing {
    try { thread(isDaemon = true) { try { open() } catch (_: Exception) {} }.join(limitMs) } catch (_: Throwable) {} // also without memory for a thread
    end()
}

/** SIGKILL ends the process at once: no code can catch it, and no hook runs. Android ends an app in this way after a crash. The rest runs only if the signal did not end it. */
private fun endProcess(): Nothing { Process.killProcess(Process.myPid()); Runtime.getRuntime().halt(10); error("the process did not end") }
