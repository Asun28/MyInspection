package nz.myinspection.app.media

import java.io.*
import java.lang.reflect.Proxy
import kotlin.concurrent.thread
import kotlin.test.*
import nz.myinspection.app.platform.SafeLog
import nz.myinspection.core.application.*
import nz.myinspection.core.media.*

/** Bitmap and ExifInterface have no JVM runtime, so an import runs here up to its copy, and its record step runs alone. */
class PhotoImportTest {
    private val target = PhotoTarget("room-1", itemStableId = "KIT-BENCH-01")
    private val path = MediaPaths.photoRelPath(MediaTestDirs.OWN_PROPERTY, "inspection-1", "photo-1")
    private val calls = mutableListOf<List<Any?>>()

    private fun run(open: Boolean = true, answer: (List<Any?>) -> Any?): PhotoRun = object : PhotoRun by (Proxy.newProxyInstance(javaClass.classLoader, arrayOf(PhotoRun::class.java)) { _, method, args ->
        answer((listOf(method.name) + args).also { calls += it }) } as PhotoRun) {
        override fun <T : Any> storing(ingest: () -> T): T? = if (open) ingest() else null
    }

    @Test fun `an import removes what a killed one left, copies next to the media root, and the next one waits for its end`() = MediaTestDirs.use { dirs ->
        val temp = File(dirs.container, "photo-import")
        fun import() = PhotoRuntimeStorage(dirs.root, "db").photoImport(run { PhotoPathContext(MediaTestDirs.OWN_PROPERTY, "inspection-1") }) { PhotoQualityProfile.fromStoredValue(null) }
        val copies = mutableListOf<String>(); val closed = java.util.concurrent.ConcurrentHashMap.newKeySet<Int>(); var next: Thread? = null
        fun source(number: Int): InputStream = object : InputStream() {
            override fun read(): Int {
                copies += temp.list().orEmpty().single()
                if (number == 1) next = thread { runCatching { import().save(source(2), target) } }.also { repeat(500) { _ -> if (it.state != Thread.State.BLOCKED) Thread.sleep(10) }; assertEquals(Thread.State.BLOCKED, it.state) }
                throw IOException("the provider is gone")
            }
            override fun close() { closed += number }
        }
        assertFailsWith<IOException>("the first import finds no folder") { import().save(source(0), target) }
        File(temp, "left").writeText("an original")
        assertEquals("the provider is gone", assertFailsWith<IOException> { import().save(source(1), target) }.message)
        next!!.join(10_000)
        assertFailsWith<IOException>("a failure outside of the pipeline") { PhotoImport(temp) { _, _, _, _ -> throw IOException() }.save(source(3), target) }
        assertEquals(List(3) { listOf<Any?>("pathContext", "room-1") } to setOf(0, 1, 2, 3), calls.takeLast(3) to closed)
        assertEquals(listOf(3, 0), listOf(copies.map { it.take(36) }.toSet().size, temp.list().orEmpty().size), "$copies")
    }

    @Test fun `while the app asks for a restore, no import and no photo of the camera begins`() = MediaTestDirs.use { dirs ->
        val storage = PhotoRuntimeStorage(dirs.root, "db"); val closed = run(open = false) { fail("the pipeline ran") }; val medium = PhotoQualityProfileSource { PhotoQualityProfile.MEDIUM }
        assertEquals(PhotoIngestOutcome.Unavailable, storage.photoImport(closed, medium).save("".byteInputStream(), target))
        assertEquals(PhotoIngestOutcome.Unavailable, storage.cameraPhotos(closed, medium).save(TakenPhoto(ByteArray(3), 0, 7, PhotoCut(0, 0, 1, 1)), target))
        assertEquals(emptyList(), dirs.container.walk().filter { it.isFile }.toList())
    }

    @Test fun `each answer of core has its outcome, a refused file goes, and an unrecorded one stays for the cleanup`() = MediaTestDirs.use { dirs ->
        val file = dirs.write(path, "jpeg"); val plan = PhotoIngestPlan.WriteNewAsset(path, "hash")
        fun outcome(answer: (NewAssetDiscard) -> PhotoWrite<PhotoAssociationResult>) =
            run { answer(it[6] as NewAssetDiscard) }.recordLanded(plan, "photo-1", target, PhotoSource.IMPORTED, 7, dirs.root)
        val outcomes = listOf(outcome { PhotoWrite.Done(PhotoAssociationResult.Recorded("photo-1", path, false)) }, outcome { PhotoWrite.AlreadyInRoom }, outcome { PhotoWrite.Unavailable },
            outcome { PhotoWrite.Done(PhotoAssociationResult.RejectedByGuard(path, true)) })
        assertEquals(listOf(PhotoIngestOutcome.Recorded("photo-1", path, false, 7), PhotoIngestOutcome.AlreadyInRoom, PhotoIngestOutcome.Unavailable, PhotoIngestOutcome.RejectedByGuard(path, true)), outcomes)
        assertEquals(listOf("record", plan, "photo-1", target, PhotoSource.IMPORTED, 7L) to true, calls.last().take(6) to file.exists())
        assertEquals(PhotoIngestOutcome.RejectedByGuard(path, false) to false, outcome { PhotoWrite.Done(PhotoAssociationResult.RejectedByGuard(path, !it.discard(path))) } to file.exists())
        val ends = mutableListOf<PendingPhotoLeaseDisposition>()
        outcomes.forEach { result -> PhotoIngestPendingLease("photo-1", { ends.add(it) }, SafeLog { }).apply { finish(result) }.close() }
        assertEquals(listOf(PendingPhotoLeaseDisposition.RECORDED) + List(3) { PendingPhotoLeaseDisposition.RETAIN }, ends)
    }
}
