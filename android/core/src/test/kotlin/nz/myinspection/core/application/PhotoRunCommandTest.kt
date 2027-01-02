package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.CreatedInspection
import nz.myinspection.core.capture.EvidenceGap
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.capture.ItemPhotoPolicy
import nz.myinspection.core.capture.PhotoRunItem
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.media.MediaPaths
import nz.myinspection.core.media.PhotoAssociationResult
import nz.myinspection.core.media.PhotoIngestPlan
import nz.myinspection.core.media.PhotoPathContext
import nz.myinspection.core.media.PhotoReplaceResult
import nz.myinspection.core.media.PhotoSource
import nz.myinspection.core.media.PhotoTarget
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/** The photo writes of the assembly on real SQLite, through the gate: each commits whole or not at all. */
class PhotoRunCommandTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var assembly: ApplicationAssembly
    private lateinit var property: String
    private lateinit var created: CreatedInspection
    private lateinit var old: String
    private val uuid = Uuid7Generator()
    private val discarded = mutableListOf<String>()

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        val ready = ApplicationAssembly.assemble(emptyList(), { MyInspectionDatabase(driver) }, ClockMs { NOW }, uuid)
        assembly = assertIs<AssemblyResult.Ready>(ready).assembly
        val db = assembly.database
        property = DbTestFixtures.insertProperty(db, uuid)
        val template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
        created = InspectionRepository(db, uuid, ClockMs { NOW })
            .createInspection("ROUTINE", property, null, template, NOW, photoPolicy = ItemPhotoPolicy.EVERY_RATED_ITEM)
        old = CaptureTestFixtures.insertRoomPhoto(db, uuid, created.roomInstanceIds[0])
        discarded.clear()
    }

    @AfterTest fun tearDown() = driver.close()

    private fun path(photoId: String) = MediaPaths.photoRelPath(property, created.inspectionId, photoId)

    private fun activePhotos(room: Int = 0) =
        assembly.database.photoQueries.selectByRoomInstance(created.roomInstanceIds[room]).executeAsList()

    private fun itemRows() = assembly.database.inspectionItemQueries.selectByInspection(created.inspectionId).executeAsList()

    private fun runItems() = assembly.photoRun().items(created.inspectionId, created.roomInstanceIds[1])

    private fun save(stableId: String, room: Int = 1, rateOk: Boolean = true) = assembly.photoRun().save(created.inspectionId,
        created.roomInstanceIds[room], stableId, rateOk, PhotoIngestPlan.WriteNewAsset(path("run"), "hash-run"), "run",
        PhotoSource.IMPORTED, NOW - 7) { discarded.add(it) }

    private fun retake() = assembly.photoRun().replace(old, PhotoIngestPlan.WriteNewAsset(path("new"), "hash-new"), "new",
        PhotoSource.IMPORTED, NOW - 7) { discarded.add(it) }

    @Test fun `the stored path is the one of an active photo, and a replaced or an unknown photo has none`() {
        assertEquals(activePhotos().single().rel_path, assembly.photoRun().storedPath(old)); retake()
        assertEquals(listOf(path("new"), null, null), listOf("new", old, "none").map(assembly.photoRun()::storedPath))
    }

    @Test fun `a retake records the new photo as the one active photo of the room`() {
        assertEquals(PhotoWrite.Done(PhotoReplaceResult.Replaced("new")), retake())
        val active = activePhotos().single()
        assertEquals(listOf("new", path("new"), "IMPORTED", NOW - 7), listOf(active.id, active.rel_path, active.source, active.exif_time_ms))
    }

    @Test fun `a refused retake keeps the old photo and discards the new file`() {
        CaptureTestFixtures.finalize(assembly.database, created.inspectionId)
        assertIs<PhotoReplaceResult.Refused>(assertIs<PhotoWrite.Done<PhotoReplaceResult>>(retake()).result)
        assertEquals(listOf(old), activePhotos().map { it.id })
        assertEquals(listOf(path("new")), discarded)
    }

    @Test fun `a retired assembly keeps the old photo and discards nothing`() {
        assembly.retire()
        assertEquals(PhotoWrite.Unavailable, retake())
        assertEquals(listOf(old), activePhotos().map { it.id })
        assertEquals(emptyList(), discarded)
    }

    @Test fun `a run photo rates its item OK and links the photo to it, and the item leaves the run`() {
        assertEquals(listOf(PhotoRunItem("BED-WALL-01", rated = false)), runItems())
        assertEquals(PhotoWrite.Done(PhotoAssociationResult.Recorded("run", path("run"), false)), save("BED-WALL-01"))
        val item = itemRows().single()
        assertEquals(listOf("BED-WALL-01", "GOOD"), listOf(item.stable_id, item.status))
        val photo = activePhotos(1).single()
        assertEquals(listOf("run", item.id, "IMPORTED", NOW - 7), listOf(photo.id, photo.inspection_item_id, photo.source, photo.exif_time_ms))
        assertEquals(emptyList(), runItems())
    }

    @Test fun `with rate OK off a run photo is recorded on the stable id and adds no rating`() {
        assertEquals(PhotoWrite.Done(PhotoAssociationResult.Recorded("run", path("run"), false)), save("BED-WALL-01", rateOk = false))
        assertEquals("BED-WALL-01", activePhotos(1).single().item_stable_id)
        assertEquals(emptyList(), itemRows())
    }

    @Test fun `a refused run photo rolls its rating back and discards the new file once`() {
        // KIT-ROOM-01 is a room panorama: rate OK rates it, and then the recorder refuses an item photo for it.
        assertEquals(PhotoWrite.Done(PhotoAssociationResult.RejectedByGuard(path("run"), false)), save("KIT-ROOM-01", room = 0))
        assertEquals(emptyList(), itemRows())
        assertEquals(listOf(old), activePhotos().map { it.id })
        assertEquals(listOf(path("run")), discarded)
    }

    @Test fun `a retired assembly stores neither the rating nor the run photo and discards nothing`() {
        assembly.retire()
        assertEquals(PhotoWrite.Unavailable, save("BED-WALL-01"))
        assertEquals(emptyList(), itemRows())
        assertEquals(emptyList(), activePhotos(1))
        assertEquals(emptyList(), discarded)
    }

    private fun target(stableId: String?, room: Int = 0) = PhotoTarget(created.roomInstanceIds[room], itemStableId = stableId, privacyFlag = stableId != null)

    private fun stored(photoId: String, file: String = path(photoId)) = PhotoIngestPlan.ReuseExistingAsset(file, "hash-$photoId")

    private fun record(photoId: String, target: PhotoTarget, plan: PhotoIngestPlan = PhotoIngestPlan.WriteNewAsset(path(photoId), "hash-$photoId")) =
        assembly.photoRun().record(plan, photoId, target, PhotoSource.IMPORTED, NOW - 7) { discarded.add(it) }

    private fun recorded(photoId: String, stored: String? = null) = PhotoWrite.Done(PhotoAssociationResult.Recorded(photoId, path(stored ?: photoId), stored != null))

    private fun kitchen() = assertNotNull(assembly.captureReads().draft(created.inspectionId)).rooms[0].items.map { Triple(it.status, it.note, it.gaps) }

    @Test fun `a photo of the room and one of an unrated item end their gaps and rate nothing`() {
        assembly.database.photoQueries.softDelete(NOW, old)
        assertEquals(listOf(EvidenceGap.STATUS, EvidenceGap.ROOM_PHOTO), kitchen()[0].third)
        assertEquals(listOf(recorded("room"), recorded("bench")), listOf(record("room", target(null)), record("bench", target("KIT-BENCH-01"))))
        assertEquals(List(2) { Triple(null, null, listOf(EvidenceGap.STATUS)) }, kitchen())
        assembly.roomSaver().save(RoomSave(created.inspectionId, created.roomInstanceIds[0], listOf(ItemAnswer("KIT-BENCH-01", "FAIR", "Worn"))))
        assertEquals(recorded("more"), record("more", target("KIT-BENCH-01")))
        assertEquals(Triple("FAIR", "Worn", emptyList()), kitchen()[1])
        assertEquals(setOf(listOf("room", null, "IMPORTED", NOW - 7, 0L), listOf("bench", "KIT-BENCH-01", "IMPORTED", NOW - 7, 1L)),
            activePhotos().filter { it.id != "more" }.map { listOf(it.id, it.item_stable_id, it.source, it.exif_time_ms, it.privacy_flag) }.toSet())
    }

    @Test fun `the path context names the property and the inspection, and a content is found in its own property only`() {
        record("one", target(null))
        val run = assembly.photoRun()
        assertEquals(PhotoPathContext(property, created.inspectionId), run.pathContext(created.roomInstanceIds[1]))
        assertEquals(listOf(listOf(path("one")), emptyList(), emptyList()), listOf(run.activeAssets(property, "hash-one"),
            run.activeAssets(property, "hash-two"), run.activeAssets(DbTestFixtures.insertProperty(assembly.database, uuid), "hash-one")))
        assembly.database.photoQueries.softDelete(NOW, "one")
        assertEquals(emptyList(), run.activeAssets(property, "hash-one"))
    }

    @Test fun `the item of the room photo and a discarded draft take no photo`() {
        assertEquals(PhotoWrite.Done(PhotoAssociationResult.RejectedByGuard(path("a"), false)), record("a", target("KIT-ROOM-01")))
        assertIs<DiscardOutcome.Discarded>(assembly.drafts().discard(created.inspectionId))
        assertEquals(PhotoWrite.Done(PhotoAssociationResult.RejectedByGuard(path("b"), true)), record("b", target(null)))
        assertEquals(PhotoWrite.Done(PhotoAssociationResult.RejectedByGuard(path("a"), false)), record("c", target(null), stored("a")))
        assertEquals(listOf(path("a")) to listOf(old), discarded to activePhotos().map { it.id })
    }

    @Test fun `a stored photo counts once for its target, not for another one in the room, and again in another room`() {
        record("one", target(null))
        assertEquals(recorded("one", stored = "one"), record("two", target(null), stored("one")))
        assertEquals(PhotoWrite.AlreadyInRoom, record("two", target("KIT-BENCH-01"), stored("one")))
        record("bench", target("KIT-BENCH-01"))
        assertEquals(recorded("bench", stored = "bench"), record("two", target("KIT-BENCH-01"), stored("bench")))
        assertEquals(recorded("two", stored = "one"), record("two", target("BED-WALL-01", room = 1), stored("one")))
        save("BED-WALL-01")
        val byRow = CaptureTestFixtures.insertRoomPhoto(assembly.database, uuid, created.roomInstanceIds[1], itemRows().single().id, "hash-row")
        assertEquals(PhotoWrite.AlreadyInRoom, record("three", target(null, room = 1), stored("row", "photos/$byRow.jpg")))
        assertEquals(PhotoWrite.Done(PhotoAssociationResult.Recorded(byRow, "photos/$byRow.jpg", true)),
            record("three", target("BED-WALL-01", room = 1), stored("row", "photos/$byRow.jpg")))
        assertEquals(PhotoWrite.AlreadyInRoom, record("four", target(null), stored("one", path("copy"))))
        assertEquals(listOf(3, 3), listOf(activePhotos().size, activePhotos(1).size))
        assertFailsWith<Exception> { record("four", target(null), PhotoIngestPlan.WriteNewAsset(path("four"), "hash-one")) }
        assertEquals(listOf(path("four")), discarded) // the stored row has lost its file, and the new file has no row
    }

    @Test fun `a photo that names only the row of its item fails, and a retired assembly records nothing`() {
        assertFailsWith<IllegalArgumentException> { record("a", PhotoTarget(created.roomInstanceIds[0], inspectionItemId = "row")) }
        assembly.retire()
        assertEquals(PhotoWrite.Unavailable, record("a", target(null)))
        assertEquals(emptyList<String>() to listOf(old), discarded to activePhotos().map { it.id })
    }

    private fun inRun(photoId: String, stableId: String? = "BED-WALL-01", rateOk: Boolean = true, plan: PhotoIngestPlan = PhotoIngestPlan.WriteNewAsset(path(photoId), "hash-$photoId")) =
        assembly.photoRun().inRun(rateOk).record(plan, photoId, target(stableId, room = 1).copy(privacyFlag = false), PhotoSource.CAMERA, NOW - 7) { discarded.add(it) }

    @Test fun `in a run an item photo brings the OK rating when the choice is on, and a photo of the room brings none`() {
        assertEquals(listOf(recorded("room"), recorded("plain")), listOf(inRun("room", stableId = null), inRun("plain", rateOk = false)))
        assertEquals(emptyList(), itemRows())
        assertEquals(recorded("rated"), inRun("rated"))
        assertEquals(listOf("BED-WALL-01" to "GOOD"), itemRows().map { it.stable_id to it.status })
        assertEquals(setOf("room" to null, "plain" to "BED-WALL-01", "rated" to "BED-WALL-01"), activePhotos(1).map { it.id to it.item_stable_id }.toSet())
        assertEquals(List(3) { "CAMERA" to NOW - 7 }, activePhotos(1).map { it.source to it.exif_time_ms })
    }

    @Test fun `a repeated run photo adds no photo and no rating, the content of another target leaves the item unrated, and a finished inspection keeps its rows`() {
        assertEquals(recorded("one"), inRun("one", rateOk = false))
        assertEquals(recorded("one", stored = "one"), inRun("two", plan = stored("one"))) // the item has the photo and no rating yet
        val once = activePhotos(1) to itemRows(); assertEquals(listOf("one") to listOf("GOOD"), once.first.map { it.id } to once.second.map { it.status })
        assertEquals(recorded("one", stored = "one"), inRun("three", plan = stored("one")))
        assertEquals(once, activePhotos(1) to itemRows())
        assembly.roomSaver().save(RoomSave(created.inspectionId, created.roomInstanceIds[1], listOf(ItemAnswer("BED-WALL-01", "POOR", "Worn"))))
        assertEquals(listOf(recorded("one", stored = "one"), recorded("more")), listOf(inRun("four", plan = stored("one")), inRun("more")))
        val plan = activePhotos().single().let { PhotoIngestPlan.ReuseExistingAsset(it.rel_path, it.content_hash) } // the photo of the room
        assertEquals(PhotoWrite.AlreadyInRoom, assembly.photoRun().save(created.inspectionId, created.roomInstanceIds[0], "KIT-BENCH-01", true, plan, "five", PhotoSource.CAMERA, null) { discarded.add(it) })
        assertEquals(listOf(Triple("BED-WALL-01", "POOR", "Worn")), itemRows().map { Triple(it.stable_id, it.status, it.note) })
        assertEquals(listOf(listOf(old), listOf("more", "one"), emptyList()), listOf(activePhotos().map { it.id }, activePhotos(1).map { it.id }.sorted(), discarded))
        CaptureTestFixtures.finalize(assembly.database, created.inspectionId); val finished = listOf(activePhotos(), activePhotos(1), itemRows())
        assertEquals(listOf("late", "one").map { PhotoWrite.Done(PhotoAssociationResult.RejectedByGuard(path(it), false)) }, listOf(inRun("late"), inRun("late", plan = stored("one"))))
        assertContains(assertFails { save("KIT-BENCH-01", room = 0) }.toString(), "finalize guard") // an unrated item
        assertEquals(finished to listOf(path("late")), listOf(activePhotos(), activePhotos(1), itemRows()) to discarded)
    }

    @Test fun `when the rating or the photo cannot be written, neither stays, and a second try stores each once`() {
        for ((table, gone) in listOf("inspection_item" to emptyList(), "photo" to listOf(path("one")))) {
            driver.execute(null, "CREATE TRIGGER broken BEFORE INSERT ON $table BEGIN SELECT RAISE(ABORT, 'disk full'); END", 0)
            assertContains(assertFails { inRun("one") }.toString(), "disk full")
            assertEquals(Triple(emptyList(), emptyList(), gone), Triple(itemRows(), activePhotos(1), discarded), table)
            driver.execute(null, "DROP TRIGGER broken", 0)
        }
        assertEquals(recorded("two"), inRun("two"))
        assertEquals(listOf("GOOD") to listOf("two"), itemRows().map { it.status } to activePhotos(1).map { it.id })
    }

    @Test fun `in a run an item photo with a privacy mark is not stored, and a repeat after a discard brings no rating`() {
        assertFailsWith<IllegalArgumentException> { assembly.photoRun().inRun(false).record(stored("a"), "a", target("BED-WALL-01", room = 1), PhotoSource.CAMERA, null) { discarded.add(it) } }
        assertEquals(emptyList(), activePhotos(1)); inRun("one", rateOk = false)
        assertIs<DiscardOutcome.Discarded>(assembly.drafts().discard(created.inspectionId))
        assertEquals(PhotoWrite.Done(PhotoAssociationResult.RejectedByGuard(path("one"), false)), inRun("two", plan = stored("one")))
        assertEquals(emptyList(), itemRows())
    }

    private companion object { const val NOW = CaptureTestFixtures.NOW }
}
