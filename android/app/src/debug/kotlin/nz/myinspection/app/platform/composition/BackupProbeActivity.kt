package nz.myinspection.app.platform.composition

import android.app.Activity
import android.content.ContentValues
import android.content.ContextWrapper
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore.Downloads
import android.util.Log
import java.io.File
import nz.myinspection.app.export.backup.AndroidDocuments
import nz.myinspection.app.feature.backup.*
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.ItemPhotoPolicy
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.media.ContentHash

/** Debug-only device probe: the production composition makes a backup of the rows and the photo of a cache folder, not of the app, in a new document of Downloads. */
class BackupProbeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Thread { Log.i("BACKUP-PROBE", runCatching(::probe).getOrElse { "error=$it" }); runOnUiThread(::finish) }.start()
    }

    private fun probe(): String {
        if (Build.VERSION.SDK_INT < 29) return "error=Downloads needs API 29"
        val folder = File(cacheDir, "probe-backup"); val photo = File(folder, "media/photos/p/i/1.jpg")
        check(folder.deleteRecursively() && photo.parentFile!!.mkdirs())
        val app = object : ContextWrapper(applicationContext) {
            override fun getApplicationContext() = this
            override fun getFilesDir() = folder
            override fun getNoBackupFilesDir() = File(folder, "no_backup")
            override fun getDatabasePath(name: String) = if (File(name).isAbsolute) File(name) else File(folder, name)
            override fun getSharedPreferences(name: String, mode: Int) = super.getSharedPreferences("probe_$name", mode)
        }
        val services = (AppComposition.compose(app) as CompositionResult.Ready).services
        val property = services.properties.create("1 Example Probe Road", PropertyKind.RENTAL, false) as PropertyCreation.Created
        val draft = services.drafts.start("ROUTINE", property.propertyId, null, (services.templates as TemplateCatalog.Ready).routineV2Id, 1, ItemPhotoPolicy.ADVERSE_ONLY) as DraftStart.Started
        photo.writeText("photo")
        MyInspectionDatabase(appDatabaseDriver(app, "myinspection.db")).photoQueries.insert("1", null, services.captureReads.draft(draft.inspectionId)!!.rooms.first().progress.roomInstanceId,
            "photos/p/i/1.jpg", ContentHash.sha256Hex(photo.readBytes()), null, "CAMERA", 0, 1, 1)
        val document = contentResolver.insert(Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply { put(Downloads.DISPLAY_NAME, "probe.mibk") })!!
        fun read() = runCatching { AndroidDocuments(contentResolver).openForRead(document.toString())!!.use { it.read() } }.getOrElse { it }
        val before = read()
        contentResolver.openOutputStream(document)!!.close() // insert makes a row without a file, and a file picker also makes the empty file
        Log.i("BACKUP-PROBE", "before=$before after=${read()}")
        val run = services.backupRun
        check(run.start(BackupDocument(document.toString(), document.authority!!, "probe.mibk"), RunPassword(CharArray(8) { 'x' })))
        while (run.state.phase != null) Thread.sleep(50)
        val verified = services.backupStatus.lastVerified()
        return "$document ${run.state.attempt?.run { "$outcome unfinished=$unfinished filesStay=$filesStay" }} photos=${verified?.photoFiles} inspections=${verified?.let { BackupDetailsStore.from(app).read(it.receiptId) }?.inspections}"
    }
}
