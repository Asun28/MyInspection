package nz.myinspection.app.media

import java.io.*
import java.lang.reflect.Proxy
import java.util.concurrent.CancellationException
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
        assertEquals(List(3) { listOf<Any?>("pathContext", "room-1") } to setOf(0, 1, 2, 3), calls.filter { it[0] == "pathContext" }.takeLast(3) to closed)
        assertEquals(listOf(3, 0), listOf(copies.map { it.take(36) }.toSet().size, temp.list().orEmpty().size), "$copies")
    }

    @Test fun `the copies that an import left go without a new import, and each other file stays`() = MediaTestDirs.use { dirs ->
        val temp = File(dirs.container, "photo-import"); val storage = PhotoRuntimeStorage(dirs.root, "db"); val outside = File(dirs.container, "outside").also { it.mkdirs() }
        storage.clearImportCopies(); assertFalse(temp.exists(), "a new app has no such folder, and it gets none")
        val kept = listOf(dirs.write(path, "photo"), dirs.write("$path.pending", ""), File(outside, "a.import.tmp"), File(temp, "folder/a.import.tmp"))
        (kept.drop(2) + listOf("a-1.import.tmp", "a-1.import.tmp-2.tmp", "left").map { File(temp, it) }).forEach { it.parentFile.mkdirs(); it.writeText("an original") }; dirs.alias(File(temp, "linked"), outside)
        storage.clearImportCopies()
        assertEquals(listOf("folder", "linked") to List(4) { true }, temp.list().orEmpty().sorted() to kept.map { it.isFile })
        val link = File(dirs.container, "other"); dirs.alias(link, outside); deleteImportCopies(link); assertTrue(kept[2].isFile, "the folder itself is a link")
    }

    @Test fun `a copy that cannot be deleted stops no other one, and the log names no file`() = MediaTestDirs.use { dirs ->
        val temp = File(dirs.container, "photo-import").also { it.mkdirs() }; val messages = mutableListOf<String>(); val log = SafeLog { messages += it }
        listOf("a", "b", "c").forEach { File(temp, it).writeText("an original") }
        listOf<() -> Boolean>({ false }, { throw IOException("a") }, { throw IllegalArgumentException("a") }).forEach { first -> var asked = 0; deleteImportCopies(temp, log) { _, _ -> asked++ > 0 || first() }; assertEquals(3, asked) }
        deleteImportCopies(File(temp, "a"), log); deleteImportCopies(File(temp, "no-folder"), log)
        assertEquals(listOf("delete", "cleanup", "cleanup", "delete").map { "operation=import-temp-delete reason=$it-failed" }, messages)
        assertFailsWith<OutOfMemoryError> { deleteImportCopies(temp, log) { _, _ -> throw OutOfMemoryError() } }
    }

    @Test fun `the copy of a running import stays until that import ends`() = MediaTestDirs.use { dirs ->
        val copy = File(dirs.container, "photo-import/a.import.tmp"); val clean = thread(start = false) { PhotoRuntimeStorage(dirs.root, "db").clearImportCopies() }
        PhotoImport(copy.parentFile) { _, folder, _, _ ->
            folder.mkdirs(); copy.writeText("a running import"); clean.start(); repeat(500) { if (clean.state != Thread.State.BLOCKED) Thread.sleep(10) }
            PhotoIngestOutcome.Unavailable.also { assertEquals(Thread.State.BLOCKED to true, clean.state to copy.isFile) }
        }.save("".byteInputStream(), target)
        clean.join(10_000); assertFalse(copy.exists())
    }

    @Test fun `while the app asks for a restore, no import and no photo of the camera begins`() = MediaTestDirs.use { dirs ->
        val storage = PhotoRuntimeStorage(dirs.root, "db"); val closed = run(open = false) { fail("the pipeline ran") }; val medium = PhotoQualityProfileSource { PhotoQualityProfile.MEDIUM }
        assertEquals(PhotoIngestOutcome.Unavailable, storage.photoImport(closed, medium).save("".byteInputStream(), target))
        assertEquals(PhotoIngestOutcome.Unavailable, storage.cameraPhotos(closed, medium).save(TakenPhoto(ByteArray(3), 0, 7, PhotoCut(0, 0, 1, 1)), target))
        assertEquals(emptyList(), dirs.container.walk().filter { it.isFile }.toList())
    }

    @Test fun `a photo that core recorded before an error is stored, and each other error is thrown`() = MediaTestDirs.use { dirs ->
        // Its first close gives the error, as a real source does.
        fun source(end: Throwable?, read: () -> Int) = object : InputStream() { var left = end; override fun read() = read(); override fun close() { left?.let { left = null; throw it } } }
        fun import(error: Throwable, end: Throwable? = null, stored: () -> String?) = PhotoRuntimeStorage(dirs.root, "db").photoImport(run { if (it[0] == "storedPath") stored() else PhotoPathContext(MediaTestDirs.OWN_PROPERTY, "inspection-1") }) { PhotoQualityProfile.MEDIUM }
            .save(source(end) { throw error }, target)
        fun closed(error: Throwable, answer: PhotoIngestOutcome) = PhotoImport(File("no-folder")) { photo, _, _, _ -> photo.close(); answer }.save(source(error) { -1 }, target)
        listOf(IOException("gone"), OutOfMemoryError()).forEach { error ->
            val stored = import(error) { path }; assertEquals(PhotoIngestOutcome.Recorded(calls.last()[1] as String, path, false, null), stored)
            listOf(stored, PhotoIngestOutcome.RejectedUndecodable(0, 0)).forEach { assertEquals(it, closed(error, it)) }
            assertEquals(PhotoIngestOutcome.Unavailable, PhotoRuntimeStorage(dirs.root, "db").photoImport(run(open = false) { fail("a question to core") }) { PhotoQualityProfile.MEDIUM }.save(source(error) { -1 }, target))
            listOf<() -> String?>({ null }, { throw IllegalStateException("closed") }, { throw OutOfMemoryError("core") }).forEach { core -> assertSame(error, assertFails { import(error, IOException("close"), core) }) }
        }
        listOf<() -> Unit>({ import(CancellationException()) { path } }, { import(IOException()) { throw CancellationException() } }, { closed(CancellationException(), PhotoIngestOutcome.Unavailable) },
            { import(IOException(), CancellationException()) { path } }, { import(IOException(), CancellationException()) { null } }).forEach { assertFailsWith<CancellationException> { it() } }
        listOf<() -> Unit>({ import(StackOverflowError()) { path } }, { import(IOException()) { throw StackOverflowError() } }, { import(IOException(), StackOverflowError()) { path } }, { import(IOException(), StackOverflowError()) { null } }, { closed(StackOverflowError(), PhotoIngestOutcome.Unavailable) }).forEach { assertFailsWith<StackOverflowError> { it() } }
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

    @Test fun `a photo takes the place of an old one, each other answer has its outcome, and without the old one it is recorded as new`() = MediaTestDirs.use { dirs ->
        val plan = PhotoIngestPlan.ReuseExistingAsset(path, "hash"); val refused = PhotoAssociationResult.RejectedByGuard(path, true); val asked = mutableListOf<Any?>()
        fun outcome(answer: PhotoWrite<PhotoReplaceResult>) = run { asked.add(it.take(2)); if (it[0] == "replace") answer else PhotoWrite.Done(PhotoAssociationResult.Recorded("photo-1", path, false)) }
            .recordLanded(plan, "photo-1", target, PhotoSource.CAMERA, 7, dirs.root, replaces = "old")
        assertEquals(listOf(PhotoIngestOutcome.Recorded("photo-1", path, true, 7), PhotoIngestOutcome.RejectedByGuard(path, true), PhotoIngestOutcome.Unavailable, PhotoIngestOutcome.Unavailable),
            listOf(PhotoWrite.Done(PhotoReplaceResult.Replaced("photo-1")), PhotoWrite.Done(PhotoReplaceResult.Refused(refused)), PhotoWrite.Done(PhotoReplaceResult.SameContentOldRemoved), PhotoWrite.Unavailable).map(::outcome))
        assertEquals(List<Any?>(4) { listOf<Any?>("replace", "old") }, asked); asked.clear()
        assertEquals<Any>(PhotoIngestOutcome.Recorded("photo-1", path, false, 7) to listOf<Any?>(listOf<Any?>("replace", "old"), listOf<Any?>("record", plan)), outcome(PhotoWrite.Done(PhotoReplaceResult.OldPhotoNotActive)) to asked)
    }

    @Test fun `in a run the record step stores a photo through the save of the run, also after an old photo that is gone`() = MediaTestDirs.use { dirs ->
        val plan = PhotoIngestPlan.WriteNewAsset(path, "hash"); val stored = PhotoAssociationResult.Recorded("photo-1", path, false)
        fun outcome(rateOk: Boolean, replaces: String?) = run { when (it[0]) { "pathContext" -> PhotoPathContext(MediaTestDirs.OWN_PROPERTY, "inspection-1"); "replace" -> PhotoWrite.Done(PhotoReplaceResult.OldPhotoNotActive); else -> PhotoWrite.Done(stored) } }
            .inRun(rateOk).recordLanded(plan, "photo-1", target, PhotoSource.CAMERA, 7, dirs.root, replaces).also { assertEquals(PhotoIngestOutcome.Recorded("photo-1", path, false, 7), it) }
        fun asked(rateOk: Boolean) = listOf(listOf("pathContext", "room-1"), listOf("save", "inspection-1", "room-1", "KIT-BENCH-01", rateOk, plan, "photo-1", PhotoSource.CAMERA, 7L))
        for (rateOk in listOf(true, false)) { calls.clear(); outcome(rateOk, replaces = null); assertEquals(asked(rateOk), calls.map { it.take(9) }) }
        calls.clear(); outcome(true, replaces = "old"); assertEquals(listOf("replace", "old") to asked(true), calls[0].take(2) to calls.drop(1).map { it.take(9) })
    }

    @Test fun `a retake that fails before its record or in it keeps the old photo, and one that fails after it stored the new photo once, also after a second try`() = MediaTestDirs.use { dirs ->
        val plan = PhotoIngestPlan.WriteNewAsset(path, "hash")
        /** The number of the stored photo for each save, null after an error, and the photos that core holds at the end. */
        fun retake(vararg faults: String): Pair<List<Int?>, List<Int>> {
            val active = mutableListOf("old"); val ids = mutableListOf("old"); var fault = ""
            val core = run { call -> when (call[0]) {
                "storedPath" -> if (fault == "answer lost") throw IllegalStateException("closed") else path.takeIf { call[1] in active }
                "replace" -> if (fault == "in") throw IllegalStateException("rolled back") else PhotoWrite.Done(if (active.remove(call[1])) PhotoReplaceResult.Replaced(call[3] as String).also { active += it.photoId } else PhotoReplaceResult.OldPhotoNotActive)
                else -> PhotoWrite.Done(PhotoAssociationResult.Recorded(active.find { it != "old" } ?: (call[2] as String).also { active += it }, path, false)) // One content counts once for its target.
            } }
            val photos = CameraPhotos({ PhotoQualityProfile.MEDIUM }, { 1_000 }, object : CameraSteps<String> {
                override fun bounds(jpeg: ByteArray) = 9 to 9
                override fun decode(jpeg: ByteArray, cut: PhotoCut, sampleSize: Int) = "bitmap"
                override fun ingest(bitmap: String, orientation: Int, photoId: String, target: PhotoTarget, takenAtMs: Long, profile: PhotoQualityProfile, replaces: String?): PhotoIngestOutcome {
                    ids += photoId; if (fault == "before") throw IOException("disk full")
                    return core.recordLanded(plan, photoId, target, PhotoSource.CAMERA, takenAtMs, dirs.root, replaces).also { if (fault == "after" || fault == "answer lost") throw IOException("marker") }
                }
                override fun recycle(bitmap: String) = Unit
                override fun storedPath(photoId: String) = core.storedPath(photoId)
            })
            val saved = faults.map { fault = it; runCatching { photos.save(TakenPhoto(ByteArray(3), 0, 7, PhotoCut(0, 0, 9, 9)), target, "old") as PhotoIngestOutcome.Recorded }.getOrNull()?.let { ids.indexOf(it.photoId) } }
            return saved to active.map(ids::indexOf)
        }
        assertEquals(List(2) { listOf(null) to listOf(0) }, listOf(retake("before"), retake("in")))
        assertEquals(listOf(listOf(1) to listOf(1), listOf(null, 1) to listOf(1)), listOf(retake("after"), retake("answer lost", "none")))
        assertEquals(List(2) { listOf(null, 2) to listOf(2) }, listOf(retake("before", "none"), retake("in", "none")))
    }
}
