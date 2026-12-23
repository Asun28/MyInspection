package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.CreatedInspection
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
import nz.myinspection.core.media.PhotoReplaceResult
import nz.myinspection.core.media.PhotoSource
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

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

    private companion object { const val NOW = CaptureTestFixtures.NOW }
}
