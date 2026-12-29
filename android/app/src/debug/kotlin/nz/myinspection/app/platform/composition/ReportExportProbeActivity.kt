package nz.myinspection.app.platform.composition

import android.app.Activity
import android.content.ContextWrapper
import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.os.*
import android.util.Log
import java.io.File
import nz.myinspection.app.feature.report.ReportLinks
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.ItemPhotoPolicy
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.media.ContentHash
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.pdf.PdfExportQuality

/** Debug-only device probe: the production composition makes a PDF from the rows and photos of a cache folder, not of the app. The folder keeps the PDF and a picture of each page. */
class ReportExportProbeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Thread { Log.i("REPORT-PROBE", runCatching(::probe).getOrElse { "error=$it" }); runOnUiThread(::finish) }.start()
    }

    private fun probe(): String {
        val folder = File(cacheDir, "probe-report")
        check(folder.deleteRecursively() && File(folder, "media/photos/p/i").mkdirs())
        val app = object : ContextWrapper(applicationContext) {
            override fun getApplicationContext() = this
            override fun getFilesDir() = folder
            override fun getDatabasePath(name: String) = File(folder, name)
        }
        val services = (AppComposition.compose(app) as CompositionResult.Ready).services
        val property = services.properties.create("1 Example Probe Road", PropertyKind.RENTAL, false) as PropertyCreation.Created
        val template = (services.templates as TemplateCatalog.Ready).routineV2Id
        val id = (services.drafts.start("ROUTINE", property.propertyId, null, template, 1, ItemPhotoPolicy.ADVERSE_ONLY) as DraftStart.Started).inspectionId
        // The shown photo is red and blue, the private one red and green.
        val paths = listOf(Color.BLUE, Color.GREEN).map { right -> "photos/p/i/$right.jpg".also { path ->
            val picture = Bitmap.createScaledBitmap(Bitmap.createBitmap(intArrayOf(Color.RED, right), 2, 1, Bitmap.Config.ARGB_8888), 1600, 1200, false)
            File(folder, "media/$path").outputStream().use { picture.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        } }
        val photos = MyInspectionDatabase(appDatabaseDriver(app, "myinspection.db")).photoQueries
        for (room in services.captureReads.draft(id)!!.rooms) {
            val roomId = room.progress.roomInstanceId
            services.roomSaver.save(RoomSave(id, roomId, room.items.map { ItemAnswer(it.stableId, "GOOD", "Probe note") }))
            paths.forEachIndexed { private, path -> photos.insert("$roomId-$private", null, roomId, path, ContentHash.sha256Hex(File(folder, "media/$path").readBytes()), null, "CAMERA", private.toLong(), 1, 1) }
        }
        services.finalizer.finalize(id)
        val results = List(2) { services.reportExports.exportPdf(id, Audience.TENANT, PdfExportQuality.LOW).javaClass.simpleName }
        val pdf = File(folder, "reports").walk().single { it.isFile }
        val stored = (services.reportExports.exportPdf(id, Audience.TENANT, PdfExportQuality.LOW) as ReportExportOutcome.AlreadyThere).artifact
        val link = ReportLinks(app).link(stored, "Probe report.pdf")!!
        val seen = contentResolver.query(link, null, null, null, null)!!.use { row -> row.moveToFirst(); row.columnNames.mapIndexed { at, column -> "$column=${row.getString(at)}" } }
        return PdfRenderer(ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY)).use { opened ->
            repeat(opened.pageCount) { at -> opened.openPage(at).use { page ->
                val picture = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
                page.render(picture, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                File(folder, "page-${at + 1}.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
            } }
            "results=${results}_pages=${opened.pageCount}_bytes=${pdf.length()}_link=${link}_type=${contentResolver.getType(link)}_seen=$seen"
        }
    }
}
