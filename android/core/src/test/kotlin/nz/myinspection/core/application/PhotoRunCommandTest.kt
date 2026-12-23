package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.CreatedInspection
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.media.MediaPaths
import nz.myinspection.core.media.PhotoIngestPlan
import nz.myinspection.core.media.PhotoReplaceResult
import nz.myinspection.core.media.PhotoSource
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The photo writes of the assembly on real SQLite, through the gate: a retake that does not land keeps the old photo. */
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
        created = InspectionRepository(db, uuid, ClockMs { NOW }).createInspection("ROUTINE", property, null, template, NOW)
        old = CaptureTestFixtures.insertRoomPhoto(db, uuid, created.roomInstanceIds[0])
        discarded.clear()
    }

    @AfterTest fun tearDown() = driver.close()

    private fun path(photoId: String) = MediaPaths.photoRelPath(property, created.inspectionId, photoId)

    private fun activePhotos() = assembly.database.photoQueries.selectByRoomInstance(created.roomInstanceIds[0]).executeAsList()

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

    private companion object { const val NOW = CaptureTestFixtures.NOW }
}
