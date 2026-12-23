package nz.myinspection.core.media

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import javax.imageio.ImageIO
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator

/**
 * 「落盘 + 入库」的入库半步：一次 ingest 必须留下一条带齐元数据的 `photo` 行，写不成时必须把本次刚落的
 * 字节撤销掉——那份文件没有任何 photo 行引用，`photo.orphanedAssets()` 永远发现不了它（那条查询只找被
 * 软删的行），漏撤即是一份谁也回收不了的垃圾。
 */
class PhotoAssociationRecorderTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: MyInspectionDatabase
    private lateinit var uuid: Uuid7Generator
    private lateinit var recorder: PhotoAssociationRecorder

    /** 撤销动作的调用记录——「该撤的撤了、不该撤的一次都没碰」两侧都要能断言。 */
    private val discardCalls = mutableListOf<String>()
    private val discardOk = NewAssetDiscard { relPath -> discardCalls.add(relPath); true }
    private val discardFails = NewAssetDiscard { relPath -> discardCalls.add(relPath); false }
    private val discardThrows = NewAssetDiscard { relPath -> discardCalls.add(relPath); throw IOException("simulated disk failure") }

    /** `template_version` 有 UNIQUE(type, version)，同一个测试类里建多间巡检要各给一个版本号。 */
    private var nextTemplateVersion = 0L

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyInspectionDatabase.Schema.create(driver)
        database = MyInspectionDatabase(driver)
        uuid = Uuid7Generator()
        recorder = PhotoAssociationRecorder(database, ClockMs { RECORDED_AT })
        // TestNG 复用同一个测试类实例：这两项状态若不重置，会跨测试方法互相污染。
        discardCalls.clear()
        nextTemplateVersion = 0
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    private data class Fixture(val propertyId: String, val inspectionId: String, val roomInstanceId: String)

    private fun draftFixture(roomKey: String = "BEDROOM", propertyId: String? = null): Fixture {
        val actualPropertyId = propertyId ?: DbTestFixtures.insertProperty(database, uuid)
        val templateVersionId = DbTestFixtures.insertTemplateVersion(database, uuid, version = ++nextTemplateVersion)
        val inspectionId = DbTestFixtures.insertDraftInspection(database, uuid, actualPropertyId, templateVersionId)
        val roomInstanceId = DbTestFixtures.insertRoomInstance(database, uuid, inspectionId, roomKey = roomKey)
        return Fixture(actualPropertyId, inspectionId, roomInstanceId)
    }

    private fun finalize(inspectionId: String) {
        database.inspectionQueries.finalizeIfDraft(
            finalized_at = DbTestFixtures.NOW + 1, data_hash = "h", updated_at = DbTestFixtures.NOW + 1, id = inspectionId,
        )
    }

    private fun newPlan(fixture: Fixture, photoId: String, hash: String) = PhotoIngestPlan.WriteNewAsset(
        relPath = MediaPaths.photoRelPath(fixture.propertyId, fixture.inspectionId, photoId),
        contentHash = hash,
    )

    @Test
    fun `a landed new asset becomes a row carrying rel_path, hash, exif time, source and privacy flag`() {
        val fixture = draftFixture()
        val photoId = uuid.next()
        val plan = newPlan(fixture, photoId, "hash-a")

        val result = recorder.record(
            plan = plan,
            photoId = photoId,
            target = PhotoTarget(roomInstanceId = fixture.roomInstanceId, inspectionItemId = null, privacyFlag = true),
            source = PhotoSource.IMPORTED,
            exifTimeMs = EXIF_TIME_MS,
            discard = discardOk,
        )

        assertEquals(PhotoAssociationResult.Recorded(photoId, plan.relPath, reusedExistingAsset = false), result)
        val row = database.photoQueries.selectById(photoId).executeAsOne()
        assertEquals(plan.relPath, row.rel_path)
        assertEquals("hash-a", row.content_hash)
        assertEquals(fixture.roomInstanceId, row.room_instance_id)
        assertNull(row.inspection_item_id, "a room-level panorama hangs off the room only")
        assertEquals(EXIF_TIME_MS, row.exif_time_ms, "拍摄时间必须与巡检时间分开入库（需求 §5）")
        assertEquals("IMPORTED", row.source)
        assertEquals(1L, row.privacy_flag, "含租客物品的标记必须落库，报告据此排除")
        assertEquals(RECORDED_AT, row.created_at)
        assertEquals(RECORDED_AT, row.updated_at)
        assertEquals(emptyList(), discardCalls, "成功入库不得触发任何撤销")
    }

    @Test
    fun `an EXIF time of 0 or less is stored as no capture time, for a room photo and for an item photo`() {
        val propertyId = DbTestFixtures.insertProperty(database, uuid)
        // The item definitions exist before the inspection: a template version in use takes no new one.
        val template = CaptureTestFixtures.insertRoutineTemplate(database, uuid)
        val inspectionId = DbTestFixtures.insertDraftInspection(database, uuid, propertyId, template)
        val fixture = Fixture(propertyId, inspectionId, DbTestFixtures.insertRoomInstance(database, uuid, inspectionId))
        val stored = listOf(null, "BED-WALL-01").map { stableId ->
            listOf(-43_190_000L, 0L, 1L).map { exif ->
                val id = uuid.next()
                val target = PhotoTarget(fixture.roomInstanceId, itemStableId = stableId)
                val plan = newPlan(fixture, id, "hash-$stableId-$exif")
                assertIs<PhotoAssociationResult.Recorded>(recorder.record(plan, id, target, PhotoSource.IMPORTED, exif, discardOk))
                database.photoQueries.selectById(id).executeAsOne().exif_time_ms
            }
        }
        assertEquals(listOf(listOf(null, null, 1L), listOf(null, null, 1L)), stored, "room photo, item photo")
    }

    @Test
    fun `a camera photo attached to an item lands with source CAMERA and privacy flag 0`() {
        val fixture = draftFixture()
        val itemId = uuid.next()
        database.inspectionItemQueries.insert(
            id = itemId, inspection_id = fixture.inspectionId, room_instance_id = fixture.roomInstanceId,
            stable_id = "wall-1", status = "GOOD", note = null, wear_or_damage = null,
            created_at = DbTestFixtures.NOW, updated_at = DbTestFixtures.NOW,
        )
        val photoId = uuid.next()

        recorder.record(
            plan = newPlan(fixture, photoId, "hash-cam"),
            photoId = photoId,
            target = PhotoTarget(roomInstanceId = fixture.roomInstanceId, inspectionItemId = itemId, privacyFlag = false),
            source = PhotoSource.CAMERA,
            exifTimeMs = null,
            discard = discardOk,
        )

        val row = database.photoQueries.selectById(photoId).executeAsOne()
        assertEquals(itemId, row.inspection_item_id)
        assertEquals("CAMERA", row.source, "来源标记必须如实反映管线，不能写死一个值")
        assertEquals(0L, row.privacy_flag)
        assertNull(row.exif_time_ms, "相机路径没有拍摄时间可用时留空，不得伪造一个")
    }

    @Test
    fun `reusing an existing asset adds a SECOND association to the same file and never discards it`() {
        val first = draftFixture()
        val firstPhotoId = uuid.next()
        val firstPlan = newPlan(first, firstPhotoId, "shared-hash")
        recorder.record(firstPlan, firstPhotoId, PhotoTarget(first.roomInstanceId), PhotoSource.CAMERA, null, discardOk)

        // 同一物业内跨房间/跨巡检的同内容照片可复用同一份物理文件。
        val second = draftFixture(roomKey = "KITCHEN", propertyId = first.propertyId)
        val secondPhotoId = uuid.next()
        val reusePlan = PhotoIngestPlan.ReuseExistingAsset(relPath = firstPlan.relPath, contentHash = "shared-hash")

        val result = recorder.record(reusePlan, secondPhotoId, PhotoTarget(second.roomInstanceId), PhotoSource.IMPORTED, null, discardOk)

        assertEquals(PhotoAssociationResult.Recorded(secondPhotoId, firstPlan.relPath, reusedExistingAsset = true), result)
        assertEquals(firstPlan.relPath, database.photoQueries.selectById(firstPhotoId).executeAsOne().rel_path)
        assertEquals(firstPlan.relPath, database.photoQueries.selectById(secondPhotoId).executeAsOne().rel_path)
        assertEquals(
            listOf(firstPlan.relPath),
            database.photoQueries.selectActiveAssetsByPropertyAndContentHash(first.propertyId, "shared-hash").executeAsList(),
            "两条关联、一份物理文件——去重复用不再复制字节，只建关联",
        )
        assertEquals(emptyList(), discardCalls)
    }

    @Test
    fun `a finalized inspection rejects the row and the just-landed bytes are discarded`() {
        val fixture = draftFixture()
        finalize(fixture.inspectionId)
        val photoId = uuid.next()
        val plan = newPlan(fixture, photoId, "hash-a")

        val result = recorder.record(plan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discardOk)

        assertEquals(PhotoAssociationResult.RejectedByGuard(plan.relPath, orphanedFileRemains = false), result)
        assertNull(database.photoQueries.selectById(photoId).executeAsOneOrNull(), "守卫拒绝时不得有行落库")
        assertEquals(listOf(plan.relPath), discardCalls, "行没写成，本次刚落的字节必须被撤销，否则它是一份谁也发现不了的垃圾")
    }

    @Test
    fun `an inspection_item borrowed from another room rejects the row and discards the bytes`() {
        val fixture = draftFixture()
        val otherRoomId = DbTestFixtures.insertRoomInstance(database, uuid, fixture.inspectionId, roomKey = "KITCHEN")
        val itemInOtherRoom = uuid.next()
        database.inspectionItemQueries.insert(
            id = itemInOtherRoom, inspection_id = fixture.inspectionId, room_instance_id = otherRoomId,
            stable_id = "sink-1", status = "GOOD", note = null, wear_or_damage = null,
            created_at = DbTestFixtures.NOW, updated_at = DbTestFixtures.NOW,
        )
        val photoId = uuid.next()
        val plan = newPlan(fixture, photoId, "hash-a")

        val result = recorder.record(
            plan, photoId,
            PhotoTarget(roomInstanceId = fixture.roomInstanceId, inspectionItemId = itemInOtherRoom),
            PhotoSource.CAMERA, null, discardOk,
        )

        assertEquals(PhotoAssociationResult.RejectedByGuard(plan.relPath, orphanedFileRemains = false), result)
        assertNull(database.photoQueries.selectById(photoId).executeAsOneOrNull())
        assertEquals(listOf(plan.relPath), discardCalls)
    }

    @Test
    fun `a rejected REUSE never discards the shared file — those bytes belong to another association`() {
        val donor = draftFixture()
        val donorPhotoId = uuid.next()
        val donorPlan = newPlan(donor, donorPhotoId, "shared-hash")
        recorder.record(donorPlan, donorPhotoId, PhotoTarget(donor.roomInstanceId), PhotoSource.CAMERA, null, discardOk)

        val finalized = draftFixture(roomKey = "KITCHEN")
        finalize(finalized.inspectionId)
        val photoId = uuid.next()
        val reusePlan = PhotoIngestPlan.ReuseExistingAsset(relPath = donorPlan.relPath, contentHash = "shared-hash")

        val result = recorder.record(reusePlan, photoId, PhotoTarget(finalized.roomInstanceId), PhotoSource.IMPORTED, null, discardOk)

        assertEquals(PhotoAssociationResult.RejectedByGuard(donorPlan.relPath, orphanedFileRemains = false), result)
        assertEquals(emptyList(), discardCalls, "删掉复用目标就是删掉 donor 关联仍在引用的证据文件")
        assertEquals(donorPlan.relPath, database.photoQueries.selectById(donorPhotoId).executeAsOne().rel_path)
    }

    @Test
    fun `a compensation that could not remove the file is reported, not swallowed`() {
        val fixture = draftFixture()
        finalize(fixture.inspectionId)
        val photoId = uuid.next()
        val plan = newPlan(fixture, photoId, "hash-a")

        val result = recorder.record(plan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discardFails)

        assertEquals(PhotoAssociationResult.RejectedByGuard(plan.relPath, orphanedFileRemains = true), result)
        assertEquals(listOf(plan.relPath), discardCalls)
    }

    @Test
    fun `a hash that raced into the same room after the lookup propagates and still discards the new bytes`() {
        // 唯一索引 (room_instance_id, content_hash) WHERE deleted_at IS NULL：查重与入库之间若有第二条
        // ingest 抢先落了同哈希，insert 抛异常而非返回 0 行——这条路径同样不能把字节留在磁盘上。
        val fixture = draftFixture()
        val incumbentId = uuid.next()
        recorder.record(newPlan(fixture, incumbentId, "racing-hash"), incumbentId, PhotoTarget(fixture.roomInstanceId), PhotoSource.CAMERA, null, discardOk)
        discardCalls.clear()

        val photoId = uuid.next()
        val plan = newPlan(fixture, photoId, "racing-hash")

        assertFailsWith<Exception> {
            recorder.record(plan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discardOk)
        }
        assertEquals(listOf(plan.relPath), discardCalls, "异常路径同样要补偿——否则一次并发写入就永久留下一份未追踪文件")
        assertNull(database.photoQueries.selectById(photoId).executeAsOneOrNull())
    }

    @Test
    fun `a failed compensation on the exception path is attached as a suppressed cause`() {
        val fixture = draftFixture()
        val incumbentId = uuid.next()
        recorder.record(newPlan(fixture, incumbentId, "racing-hash"), incumbentId, PhotoTarget(fixture.roomInstanceId), PhotoSource.CAMERA, null, discardOk)

        val photoId = uuid.next()
        val plan = newPlan(fixture, photoId, "racing-hash")

        val thrown = assertFailsWith<Exception> {
            recorder.record(plan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discardFails)
        }
        val suppressed = assertIs<IllegalStateException>(thrown.suppressed.single())
        assertEquals("compensation failed, ${plan.relPath} is now untracked", suppressed.message)
    }

    @Test
    fun `a same-photoId retry never discards the file the winning row already references`() {
        // 同一个 photoId 重试：先到的那次已把行写成、字节也已发布到同一个路径（rel_path 由 photoId 派生）。
        // 本次 insert 撞主键失败，若照常补偿就是删掉赢家正在引用的证据——赢家若已 FINALIZED，删的就是巡检证据。
        val fixture = draftFixture()
        val photoId = uuid.next()
        val plan = newPlan(fixture, photoId, "hash-a")
        recorder.record(plan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discardOk)
        discardCalls.clear()

        assertFailsWith<Exception> {
            recorder.record(plan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discardOk)
        }

        assertEquals(emptyList(), discardCalls, "该路径仍有活跃行引用，补偿必须放手——删下去就是删掉赢家的证据")
        assertEquals(plan.relPath, database.photoQueries.selectById(photoId).executeAsOne().rel_path)
    }

    @Test
    fun `a discard that throws is reported as a failed compensation, not raised out of a guard rejection`() {
        val fixture = draftFixture()
        finalize(fixture.inspectionId)
        val photoId = uuid.next()
        val plan = newPlan(fixture, photoId, "hash-a")

        val result = recorder.record(plan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discardThrows)

        assertEquals(PhotoAssociationResult.RejectedByGuard(plan.relPath, orphanedFileRemains = true), result)
        assertEquals(listOf(plan.relPath), discardCalls)
    }

    @Test
    fun `a discard that throws on the exception path does not replace the original failure`() {
        val fixture = draftFixture()
        val incumbentId = uuid.next()
        recorder.record(newPlan(fixture, incumbentId, "racing-hash"), incumbentId, PhotoTarget(fixture.roomInstanceId), PhotoSource.CAMERA, null, discardOk)

        val photoId = uuid.next()
        val plan = newPlan(fixture, photoId, "racing-hash")

        val thrown = assertFailsWith<Exception> {
            recorder.record(plan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discardThrows)
        }
        assertFalse(thrown is IOException, "冒泡的必须仍是入库失败本身，不是补偿动作的 IO 异常")
        assertIs<IllegalStateException>(thrown.suppressed.single())
    }

    @Test
    fun `a same-photoId retry with a DIFFERENT content hash still never discards the file the winning row references`() {
        // rel_path is derived from (propertyId, inspectionId, photoId) alone, not from content — two
        // different-hash attempts with the same photoId collide on the SAME path. A hash-keyed liveness
        // check would look up the RETRY's hash (which the winner does not carry) and wrongly conclude
        // nothing references the path, deleting bytes the winner still references.
        val fixture = draftFixture()
        val photoId = uuid.next()
        val winningPlan = newPlan(fixture, photoId, "hash-winner")
        recorder.record(winningPlan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discardOk)
        discardCalls.clear()

        val retryPlan = newPlan(fixture, photoId, "hash-retry-different")
        assertEquals(winningPlan.relPath, retryPlan.relPath, "fixture assumption: rel_path is content-independent")

        assertFailsWith<Exception> {
            recorder.record(retryPlan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discardOk)
        }

        assertEquals(emptyList(), discardCalls, "the winner's rel_path must survive even though its content_hash differs from this retry's")
        assertEquals(winningPlan.relPath, database.photoQueries.selectById(photoId).executeAsOne().rel_path)
    }

    @Test
    fun `a throwing clock still triggers compensation for the already-landed bytes`() {
        val fixture = draftFixture()
        val photoId = uuid.next()
        val plan = newPlan(fixture, photoId, "hash-a")
        val recorderWithBrokenClock = PhotoAssociationRecorder(database, ClockMs { throw IllegalStateException("clock broke") })

        assertFailsWith<IllegalStateException> {
            recorderWithBrokenClock.record(plan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discardOk)
        }
        assertEquals(listOf(plan.relPath), discardCalls, "a clock failure before the insert must not leave the already-landed bytes untracked")
    }

    @Test
    fun `a compensation whose own liveness query fails does not replace the original insert failure`() {
        // Isolated driver/db so the shared fields (and the class-level tearDown that closes them) are
        // untouched — this test deliberately breaks its OWN driver mid-test.
        val sabotageDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyInspectionDatabase.Schema.create(sabotageDriver)
        val sabotageDb = MyInspectionDatabase(sabotageDriver)
        val sabotageUuid = Uuid7Generator()
        val sabotageRecorder = PhotoAssociationRecorder(sabotageDb, ClockMs { RECORDED_AT })

        val propertyId = DbTestFixtures.insertProperty(sabotageDb, sabotageUuid)
        val templateVersionId = DbTestFixtures.insertTemplateVersion(sabotageDb, sabotageUuid, version = 1)
        val inspectionId = DbTestFixtures.insertDraftInspection(sabotageDb, sabotageUuid, propertyId, templateVersionId)
        val roomInstanceId = DbTestFixtures.insertRoomInstance(sabotageDb, sabotageUuid, inspectionId)
        val photoId = sabotageUuid.next()
        val plan = PhotoIngestPlan.WriteNewAsset(
            relPath = MediaPaths.photoRelPath(propertyId, inspectionId, photoId),
            contentHash = "hash-a",
        )

        sabotageDriver.close() // every subsequent query (the insert AND the queries of compensate) now fails

        val thrown = assertFailsWith<Exception> {
            sabotageRecorder.record(plan, photoId, PhotoTarget(roomInstanceId), PhotoSource.IMPORTED, null, discardOk)
        }
        // The propagated exception must still be the INSERT failure — compensate()'s own queries
        // failing for the same underlying reason must not replace it, only attach as a suppressed cause.
        val suppressed = assertIs<IllegalStateException>(thrown.suppressed.single())
        assertEquals("compensation failed, ${plan.relPath} is now untracked", suppressed.message)
        assertEquals(emptyList(), discardCalls, "discard must never even be attempted once the liveness query itself fails")
    }

    @Test
    fun `resolvePathContext derives property and inspection from the room, so a caller cannot mismatch them`() {
        val fixture = draftFixture()
        val other = draftFixture(roomKey = "KITCHEN")

        val context = recorder.resolvePathContext(fixture.roomInstanceId)
        assertEquals(PhotoPathContext(fixture.propertyId, fixture.inspectionId), context)
        assertEquals(
            PhotoPathContext(other.propertyId, other.inspectionId),
            recorder.resolvePathContext(other.roomInstanceId),
            "另一个房间必须解析到它自己的巡检，而不是上一个的",
        )
        assertFailsWith<IllegalStateException> { recorder.resolvePathContext("no-such-room") }
    }

    /**
     * Runs [block] with a real temporary media root and a compensation that deletes through [NoFollowLeafDeletion].
     * The production compensation, `MediaFileStore.discardIn` in `:app`, is built on the same primitive.
     */
    private fun withMediaRoot(block: (File, NewAssetDiscard) -> Unit) {
        val root = createTempDirectory("core-media-test-").toFile()
        try {
            block(root, NewAssetDiscard { relPath -> NoFollowLeafDeletion.delete(root, relPath) })
        } finally {
            root.deleteRecursively()
        }
    }

    private fun land(root: File, relPath: String, text: String): File = File(root, relPath).also {
        check(it.parentFile.mkdirs())
        it.writeText(text)
    }

    @Test
    fun `a guard rejection removes the real new file and reports no orphan`() = withMediaRoot { root, discard ->
        val fixture = draftFixture()
        finalize(fixture.inspectionId)
        val photoId = uuid.next()
        val plan = newPlan(fixture, photoId, "hash-a")
        val file = land(root, plan.relPath, "new")

        val result = recorder.record(plan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discard)

        assertEquals(PhotoAssociationResult.RejectedByGuard(plan.relPath, orphanedFileRemains = false), result)
        assertFalse(file.exists(), "the rejected ingest owns this file, so the compensation removes it")
    }

    @Test
    fun `a same-photoId retry and a rejected reuse keep the real file that an active row references`() = withMediaRoot { root, discard ->
        val fixture = draftFixture()
        val photoId = uuid.next()
        val plan = newPlan(fixture, photoId, "hash-a")
        val file = land(root, plan.relPath, "winner")
        recorder.record(plan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discard)

        assertFailsWith<Exception> {
            recorder.record(newPlan(fixture, photoId, "hash-b"), photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discard)
        }
        assertEquals("winner", file.readText(), "a same-photoId retry must keep the file of the active row")

        val finalized = draftFixture(roomKey = "KITCHEN", propertyId = fixture.propertyId)
        finalize(finalized.inspectionId)
        val reuse = PhotoIngestPlan.ReuseExistingAsset(relPath = plan.relPath, contentHash = "hash-a")
        val result = recorder.record(reuse, uuid.next(), PhotoTarget(finalized.roomInstanceId), PhotoSource.IMPORTED, null, discard)

        assertEquals(PhotoAssociationResult.RejectedByGuard(plan.relPath, orphanedFileRemains = false), result)
        assertEquals("winner", file.readText(), "a rejected reuse must keep the file of the active row")
    }

    private class Shared(val owner: Fixture, val photoId: String, val reuser: Fixture, val reuseId: String, val file: File)

    /** A real JPEG, encoded by ImageIO from an image whose first pixel is set to [rgb] before encoding. */
    private fun jpeg(rgb: Int): ByteArray = ByteArrayOutputStream().also { out ->
        val image = BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB).apply { setRGB(0, 0, rgb) }
        check(ImageIO.write(image, "jpg", out))
    }.toByteArray()

    private fun landJpeg(root: File, relPath: String): File = File(root, relPath).also {
        it.parentFile.mkdirs()
        it.writeBytes(jpeg(0x336699))
    }

    /** Issue 621: photo a writes a JPEG, photo b of another room reuses its path, and photo a is removed. */
    private fun sharedFile(root: File, discard: NewAssetDiscard): Shared {
        val owner = draftFixture()
        val photoId = uuid.next()
        val plan = newPlan(owner, photoId, "hash-a")
        val file = landJpeg(root, plan.relPath)
        recorder.record(plan, photoId, PhotoTarget(owner.roomInstanceId), PhotoSource.CAMERA, null, discard)
        val reuser = draftFixture(roomKey = "KITCHEN", propertyId = owner.propertyId)
        val reuseId = uuid.next()
        val reuse = PhotoIngestPlan.ReuseExistingAsset(plan.relPath, "hash-a")
        recorder.record(reuse, reuseId, PhotoTarget(reuser.roomInstanceId), PhotoSource.IMPORTED, null, discard)
        assertEquals(1L, database.photoQueries.softDelete(deleted_at = DbTestFixtures.NOW + 1, id = photoId).value)
        return Shared(owner, photoId, reuser, reuseId, file)
    }

    /** A retry of photo a with another hash: its insert fails on the primary key, and the recorder compensates. */
    private fun retry(shared: Shared, discard: NewAssetDiscard): List<Throwable> = assertFailsWith<Exception> {
        val plan = newPlan(shared.owner, shared.photoId, "hash-retry")
        recorder.record(plan, shared.photoId, PhotoTarget(shared.owner.roomInstanceId), PhotoSource.CAMERA, null, discard)
    }.suppressed.toList()

    @Test
    fun `a retried photo id keeps the real file that an active reusing photo names, also under a discarded draft`() = withMediaRoot { root, discard ->
        val shared = sharedFile(root, discard)
        assertEquals(emptyList(), retry(shared, discard), "the file stays referenced, so the compensation reports no failure")
        assertContentEquals(jpeg(0x336699), shared.file.takeIf { it.exists() }?.readBytes(), "issue 621: photo b still names this JPEG")

        assertEquals(1L, database.inspectionQueries.discardDraft(DbTestFixtures.NOW + 2, shared.reuser.inspectionId).value)
        assertEquals(emptyList(), retry(shared, discard))
        assertContentEquals(jpeg(0x336699), shared.file.takeIf { it.exists() }?.readBytes(), "photo b of a discarded draft is still active")
    }

    @Test
    fun `a retried photo id removes the real file once no active photo names it`() = withMediaRoot { root, discard ->
        val shared = sharedFile(root, discard)
        assertEquals(1L, database.photoQueries.softDelete(deleted_at = DbTestFixtures.NOW + 2, id = shared.reuseId).value)

        assertEquals(emptyList(), retry(shared, discard))
        assertFalse(shared.file.exists(), "every photo that named the path is removed, so the compensation deletes the file")
    }

    @Test
    fun `a missing or mismatched own row never removes a real file that another active photo names`() = withMediaRoot { root, discard ->
        val fixture = draftFixture()
        val other = draftFixture(roomKey = "KITCHEN", propertyId = fixture.propertyId)
        val missingId = uuid.next()
        val mismatchedId = uuid.next()
        // The row of mismatchedId names the path of another photo id; no row has missingId.
        recorder.record(newPlan(fixture, uuid.next(), "hash-own"), mismatchedId, PhotoTarget(fixture.roomInstanceId), PhotoSource.CAMERA, null, discard)
        val plans = listOf(missingId, mismatchedId).map { newPlan(fixture, it, "hash-$it") }
        val files = plans.map { landJpeg(root, it.relPath) }
        for (plan in plans) {
            val reuse = PhotoIngestPlan.ReuseExistingAsset(plan.relPath, plan.contentHash)
            recorder.record(reuse, uuid.next(), PhotoTarget(other.roomInstanceId), PhotoSource.IMPORTED, null, discard)
        }
        finalize(fixture.inspectionId)

        for ((plan, photoId) in plans.zip(listOf(missingId, mismatchedId))) {
            val result = recorder.record(plan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.CAMERA, null, discard)
            assertEquals(PhotoAssociationResult.RejectedByGuard(plan.relPath, orphanedFileRemains = false), result)
        }
        for (file in files) {
            assertContentEquals(jpeg(0x336699), file.takeIf(File::exists)?.readBytes(), "another active photo names ${file.name}")
        }
    }

    @Test
    fun `a reference query that fails keeps the file and reports a failed compensation`() {
        val fixture = draftFixture()
        val photoId = uuid.next()
        val plan = newPlan(fixture, photoId, "hash-a")
        driver.execute(null, "ALTER TABLE photo RENAME TO photo_unreadable", 0)

        val thrown = assertFailsWith<Exception> {
            recorder.record(plan, photoId, PhotoTarget(fixture.roomInstanceId), PhotoSource.IMPORTED, null, discardOk)
        }
        assertEquals("compensation failed, ${plan.relPath} is now untracked", thrown.suppressed.single().message)
        assertEquals(emptyList(), discardCalls, "the room and property resolve, so only the reference query fails")
    }

    private companion object {
        const val RECORDED_AT = 1_700_000_555_000L
        const val EXIF_TIME_MS = 1_699_999_111_222L
    }
}
