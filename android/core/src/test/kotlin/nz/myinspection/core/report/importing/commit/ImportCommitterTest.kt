package nz.myinspection.core.report.importing.commit

import app.cash.sqldelight.db.QueryResult
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlin.io.path.createTempDirectory
import kotlin.test.*
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.db.assertInheritedIds
import nz.myinspection.core.db.assertUuidV7Ids

/** ImportCommitter on real SQLite and real temporary directories: the order of its steps and the files each outcome leaves. */
class ImportCommitterTest {
    private lateinit var f: ImportCommitFixture
    private lateinit var root: File
    private val markerDir get() = File(root, "report-import")
    private val mediaRoot get() = File(root, "media")
    @BeforeTest fun setUp() { f = ImportCommitFixture(); root = createTempDirectory("import-committer").toFile() }
    @AfterTest fun tearDown() { f.close(); root.deleteRecursively() }

    private val encoder = ImportPhotoEncoder { source, out -> out.write(source.readBytes()) }
    private val publisher = ImportPhotoPublisher { staged, media, relPath ->
        File(media, relPath).toPath().let { Files.move(staged.toPath(), Files.createDirectories(it.parent).resolve(it.fileName)) }
    }
    private fun committer(publisher: ImportPhotoPublisher = this.publisher, afterStage: () -> Unit = {}, beforeReceipt: () -> Unit = {}) =
        ImportCommitter(f.db, f.uuid, { NOW }, mediaRoot, markerDir, root, encoder, publisher, afterStage, beforeReceipt)
    private fun mediaFiles() = mediaRoot.walk().filter { it.isFile }.map { it.relativeTo(mediaRoot).invariantSeparatorsPath }.toList()
    private fun markerNames() = markerDir.list()?.sorted().orEmpty()
    private fun photoRelPaths() = f.driver.executeQuery(null, "SELECT rel_path FROM photo", { c ->
        QueryResult.Value(buildList { while (c.next().value) add(c.getString(0)!!) }) }, 0).value
    private fun sql(statement: String) = f.driver.execute(null, statement, 0)
    private fun assertNothingLeft(case: String) {
        assertEquals(0L, f.count("inspection"), case)
        assertEquals(emptyList(), mediaFiles() + markerNames(), case)
    }

    @Test fun `a commit stages the photo and marker before the draft transaction and leaves one draft, its photo and no attempt file`() {
        val seen = mutableListOf<Any>()
        val outcome = committer(afterStage = { seen.addAll(listOf(mediaFiles().size, markerNames().count { it.endsWith(".import") }, f.count("inspection"))) })
            .commit(f.plan(), f.imageBytes)
        assertEquals(listOf<Any>(1, 1, 0L), seen)
        val id = assertIs<ImportCommitOutcome.Committed>(outcome).inspectionId
        assertEquals("DRAFT", f.db.inspectionQueries.selectById(id).executeAsOne().status)
        assertEquals(1L, f.count("inspection"))
        assertEquals(photoRelPaths(), mediaFiles())
        assertEquals(emptyList(), markerNames())
    }

    @Test fun `a commit writes a UUIDv7 id on its inspection and photo rows`() {
        assertIs<ImportCommitOutcome.Committed>(committer().commit(f.plan(), f.imageBytes))
        assertUuidV7Ids(f.driver, "inspection", "photo")
    }

    @Test fun `a commit keys its import receipt and photo policy by the id of its inspection`() {
        val id = assertIs<ImportCommitOutcome.Committed>(committer().commit(f.plan(), f.imageBytes)).inspectionId
        assertInheritedIds(f.driver, id, "report_import_receipt", "inspection_photo_policy")
    }

    @Test fun `a failure while publishing, after staging or before the receipt throws and leaves nothing`() {
        val failing = listOf(
            committer(publisher = { _, _, _ -> throw IOException("publish") }),
            committer(afterStage = { throw IOException("after stage") }),
            committer(beforeReceipt = { throw IOException("before receipt") }),
        )
        failing.forEachIndexed { case, committer ->
            assertFailsWith<IOException>("case $case") { committer.commit(f.plan(), f.imageBytes) }
            assertNothingLeft("case $case")
        }
    }

    @Test fun `a live change after staging is rejected with its code and leaves nothing`() {
        val outcome = committer(afterStage = { sql("UPDATE property SET deleted_at = $NOW WHERE id = '${f.propertyId}'") }).commit(f.plan(), f.imageBytes)
        assertEquals(ImportCommitOutcome.Rejected(ImportLiveRejection.PROPERTY_INACTIVE), outcome)
        assertNothingLeft("live change")
    }

    @Test fun `a second commit of an imported source is rejected and the database keeps one receipt`() {
        val first = assertIs<ImportCommitOutcome.Committed>(committer().commit(f.plan(), f.imageBytes))
        sql("UPDATE inspection SET deleted_at = $NOW WHERE id = '${first.inspectionId}'") // no DRAFT blocks, so the source check decides
        val second = committer(afterStage = { fail("the preflight recheck refuses before staging") }).commit(f.plan(), f.imageBytes)
        assertEquals(ImportCommitOutcome.Rejected(ImportLiveRejection.SOURCE_ALREADY_IMPORTED), second)
        assertEquals(1L, f.count("report_import_receipt"))
    }

    @Test fun `an abandoned attempt of the same source with no receipt is removed before the source commits`() {
        val abandoned = f.uuid.next()
        ImportMediaStaging(markerDir, root, mediaRoot, encoder, publisher).stage(f.plan(), abandoned, listOf(f.uuid.next()), f.imageBytes)
        File(markerDir, "$abandoned.parts/leftover.src").apply { parentFile.mkdirs() }.writeText("partial")
        assertEquals(listOf("$abandoned.import", "$abandoned.parts"), markerNames())
        assertEquals(1, mediaFiles().size)
        val id = assertIs<ImportCommitOutcome.Committed>(committer(afterStage = { assertEquals(1, mediaFiles().size); assertTrue(markerNames().none { it.startsWith(abandoned) }) }).commit(f.plan(), f.imageBytes)).inspectionId
        assertEquals(id, f.db.reportInterchangeQueries.selectImportReceiptBySource(f.plan().sourceSha256).executeAsOne().inspection_id)
        assertEquals(photoRelPaths(), mediaFiles())
        assertEquals(emptyList(), markerNames())
    }

    @Test fun `an enclosing transaction or an attempt recovery cannot remove is refused before staging`() {
        assertFailsWith<IllegalStateException> { f.db.transaction { committer().commit(f.plan(), f.imageBytes) } }
        var notified = 0 // a refusal caught inside the enclosing transaction leaves it whole: a failed nested write rolls it back, a commit notifies
        f.driver.addListener("property") { notified++ }
        f.db.transaction { assertFailsWith<IllegalStateException> { committer().recover() }; runCatching { f.db.transaction { DbTestFixtures.insertProperty(f.db, f.uuid); throw IOException() } } }
        f.db.transaction { assertFailsWith<IllegalStateException> { committer().recover() }; DbTestFixtures.insertProperty(f.db, f.uuid) }
        assertEquals(2L to 1, f.count("property") to notified)
        File(markerDir, "x.parts").apply { parentFile.mkdirs() }.writeText("a file, not a directory")
        File(markerDir, "x.import").writeText(ImportCommitMarker(f.propertyId, "x", "a".repeat(64), emptyList()).lines().joinToString("\n"))
        assertFailsWith<IllegalStateException> { committer().commit(f.plan(), f.imageBytes) }
        assertEquals(listOf("x.import", "x.parts"), markerNames())
        assertEquals(0L, f.count("inspection"))
    }

    @Test fun `a live change whose attempt cannot be removed throws and keeps the marker for recovery`() {
        val committer = committer(afterStage = { sql("UPDATE property SET deleted_at = $NOW WHERE id = '${f.propertyId}'")
            File(markerDir, markerNames().single().replace(".import", ".parts")).writeText("a file") })
        assertEquals(ImportLiveRejection.PROPERTY_INACTIVE, assertFailsWith<ImportLiveRejected> { committer.commit(f.plan(), f.imageBytes) }.code)
        assertTrue(markerNames().any { it.endsWith(".import") })
    }

    @Test fun `a failure after the draft transaction commits keeps the draft and its photo`() {
        f.driver.addListener("inspection") { throw IOException("listener") }
        assertFailsWith<IOException> { committer().commit(f.plan(), f.imageBytes) }
        assertEquals(1L, f.count("inspection"))
        assertEquals(photoRelPaths(), mediaFiles())
        assertEquals(emptyList(), markerNames())
    }
}
