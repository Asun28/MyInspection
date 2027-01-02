package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.*
import nz.myinspection.core.db.*
import nz.myinspection.core.media.*
import nz.myinspection.core.media.PhotoSource.*
import kotlin.test.*

/** The photo reads of the assembly on real SQLite: a finished inspection with one kitchen photo, then a draft of its property. No photo here has a file. */
class RoomPhotoReadsTest {
    private class Draft : AutoCloseable {
        val ids = Uuid7Generator()
        var now = 1_000L
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        val assembly = assertIs<AssemblyResult.Ready>(ApplicationAssembly.assemble(emptyList(), { MyInspectionDatabase(driver) }, ClockMs { now }, ids)).assembly
        val db = assembly.database
        val repository = InspectionRepository(db, ids, ClockMs { now })
        val template = CaptureTestFixtures.insertRoutineTemplate(db, ids)
        val property = DbTestFixtures.insertProperty(db, ids).also { repository.setRepeatableRoomCount(it, "BEDROOM", 2) }
        val finished = repository.createInspection("ROUTINE", property, null, template, 1)
            .also { CaptureTestFixtures.insertRoomPhoto(db, ids, it.roomInstanceIds[0]); CaptureTestFixtures.finalize(db, it.inspectionId) }
        val draft = repository.createInspection("ROUTINE", property, null, template, 2)
        val reads = assembly.roomPhotoReads()
        override fun close() = driver.close()
        fun of(room: Int) = reads.of(draft.inspectionId, draft.roomInstanceIds[room])
        fun photo(id: String, stableId: String?, takenAtMs: Long? = 7, source: PhotoSource = CAMERA, marked: Boolean = false) = StoredPhoto(id, stableId, "photos/$id.jpg", source, takenAtMs, marked)
        fun store(photo: StoredPhoto, room: Int, at: Long, hash: String = "hash-${photo.id}") = photo.also {
            now = at
            val target = PhotoTarget(draft.roomInstanceIds[room], itemStableId = it.stableId, privacyFlag = it.hasTenantBelongings)
            assertEquals(PhotoWrite.Done(PhotoAssociationResult.Recorded(it.id, it.relPath, false)),
                assembly.photoRun().record(PhotoIngestPlan.WriteNewAsset(it.relPath, hash), it.id, target, it.source, it.takenAtMs) { true })
        }
    }

    @Test fun `a room gives its photos by creation time then id, each with its item, path, source, time and mark`() = Draft().use { it.run {
        val last = store(photo("a", "KIT-BENCH-01", takenAtMs = null, source = IMPORTED, marked = true), 0, at = 3_000, hash = "x")
        val second = store(photo("c", null, takenAtMs = 5), 0, at = 2_000, hash = "y")
        val first = store(photo("b", "KIT-BENCH-01", takenAtMs = 900), 0, at = 2_000, hash = "z")
        assertEquals(listOf(first, second, last), of(0))
    } }

    @Test fun `a photo of one bedroom is not in the other, and a photo that names only the row of its item has the item`() = Draft().use { it.run {
        val one = store(photo("one", "BED-WALL-01"), 1, at = 2_000)
        assertEquals(emptyList(), of(2))
        repository.setItemStatus(draft.inspectionId, draft.roomInstanceIds[2], "BED-WALL-01", "GOOD", null)
        val two = CaptureTestFixtures.insertRoomPhoto(db, ids, draft.roomInstanceIds[2], db.inspectionItemQueries.selectByInspection(draft.inspectionId).executeAsOne().id, now = 9)
        assertEquals(listOf(listOf(one), listOf(photo(two, "BED-WALL-01", takenAtMs = 9))), listOf(of(1), of(2)))
    } }

    @Test fun `a retake takes the place of the old photo, and a photo whose file is gone stays`() = Draft().use { it.run {
        val room = store(photo("room", null), 0, at = 2_000)
        val old = store(photo("old", "KIT-BENCH-01", marked = true), 0, at = 2_500)
        assertEquals(listOf(room, old), of(0))
        val new = photo("new", "KIT-BENCH-01", takenAtMs = 8, source = IMPORTED, marked = true)
        assembly.photoRun().replace("old", PhotoIngestPlan.WriteNewAsset(new.relPath, "hash-new"), "new", IMPORTED, 8) { true }
        db.mediaArchiveQueries.insertLocalAssetState(new.relPath, "hash-new", 1, "ARCHIVED", 1, "test")
        assertEquals(listOf(room, new), of(0))
    } }

    @Test fun `only a room of an active draft gives photos`() = Draft().use { it.run {
        assertEquals(listOf(store(photo("own", null), 0, at = 2_000)), of(0))
        assertNull(reads.of(draft.inspectionId, finished.roomInstanceIds[0]), "a room of another inspection")
        assertNull(reads.of(finished.inspectionId, finished.roomInstanceIds[0]), "a finished inspection")
        assertIs<DiscardOutcome.Discarded>(assembly.drafts().discard(draft.inspectionId))
        assertNull(of(0), "a discarded draft")
    } }
}
