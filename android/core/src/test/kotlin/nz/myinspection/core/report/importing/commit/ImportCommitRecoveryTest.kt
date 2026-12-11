package nz.myinspection.core.report.importing.commit

import java.io.File
import java.nio.file.Files
import java.nio.file.NotDirectoryException
import kotlin.io.path.createTempDirectory
import kotlin.test.*
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.media.MediaPaths

/** ImportCommitRecovery on real SQLite and real temporary directories, from the files a process death leaves behind. */
class ImportCommitRecoveryTest {
    private lateinit var f: ImportCommitFixture
    private lateinit var root: File
    private lateinit var id: String
    private lateinit var photoId: String
    private val markerDir get() = File(root, "report-import")
    private val mediaRoot get() = File(root, "media")
    private val photo get() = File(mediaRoot, MediaPaths.photoRelPath(f.propertyId, id, photoId))
    @BeforeTest fun setUp() { f = ImportCommitFixture(); id = f.uuid.next(); photoId = f.uuid.next(); root = createTempDirectory("import-recovery").toFile() }
    @AfterTest fun tearDown() { f.close(); root.deleteRecursively() }
    private fun recovery() = ImportCommitRecovery(f.db, mediaRoot, markerDir)
    private fun markerNames() = markerDir.list()?.sorted().orEmpty()
    private fun stage() = ImportMediaStaging(markerDir, root, mediaRoot, { source, out -> out.write(source.readBytes()) }) { staged, media, relPath ->
        File(media, relPath).toPath().let { Files.move(staged.toPath(), Files.createDirectories(it.parent).resolve(it.fileName)) }
    }.stage(f.plan(), id, listOf(photoId), f.imageBytes)
    private fun interrupted(vararg attemptFiles: String) {
        File(markerDir, "$id.import").apply { parentFile.mkdirs() }.writeText(ImportCommitMarker(f.propertyId, id, "a".repeat(64), listOf(photoId)).lines().joinToString("\n", postfix = "\n"))
        attemptFiles.forEach { File(markerDir, "$id.parts/$it").apply { parentFile.mkdirs() }.writeText("partial") }
    }
    /** A junction on Windows, which needs no privilege, and a symbolic link elsewhere; returns the exit code of mklink. */
    private fun alias(link: File, target: File) = if (File.separatorChar == '/') Files.createSymbolicLink(link.toPath(), target.toPath()).let { 0 }
        else ProcessBuilder("cmd", "/c", "mklink", "/J", link.path, target.path).redirectErrorStream(true).start().apply { inputStream.readBytes() }.waitFor()
    @Test fun `an attempt interrupted at the marker, during staging or after staging loses every file and is reported as discarded`() {
        val deaths = listOf({ interrupted("$photoId.src") }, { interrupted("$photoId.jpg-1.tmp") }, { stage(); assertTrue(photo.isFile) })
        deaths.forEachIndexed { death, interrupt ->
            interrupt(); assertEquals(ImportRecoveryResult(discarded = listOf(id)), recovery().run(), "death $death")
            assertEquals(emptyList(), markerNames() + mediaRoot.walk().filter { it.isFile }.map { it.name }, "death $death")
        }
    }

    @Test fun `a committed attempt keeps its draft and photo and loses only its attempt files and marker`() {
        stage(); ImportDraftWriter(f.db, f.uuid, { NOW }).write(f.plan(), ImportDraftIds(id, listOf(photoId)))
        interrupted("$photoId.src")
        assertEquals(ImportRecoveryResult(committed = listOf(id)), recovery().run())
        assertContentEquals(f.photoBytes, photo.readBytes())
        assertEquals("DRAFT", f.db.inspectionQueries.selectById(id).executeAsOne().status)
        assertEquals(emptyList(), markerNames())
    }

    @Test fun `a lone marker temporary is deleted, and a renamed or torn marker is retained with its files`() {
        stage()
        assertTrue(File(markerDir, "$id.import").renameTo(File(markerDir, "other.import")))
        val torn = List(4) { "${f.uuid.next()}.import" }.sorted()
        val faults = listOf<(List<String>) -> List<String>>({ it.take(3) }, { listOf("OTHER") + it.drop(1) }, { it.take(3) + "A".repeat(64) }, { it + "../escape" })
        torn.zip(faults) { name, fault -> File(markerDir, name).writeText(fault(listOf(ImportCommitMarker.HEADER, f.propertyId, name.removeSuffix(".import"), "a".repeat(64))).joinToString("\n")) }
        listOf("${f.uuid.next()}.import.tmp", "other.import.tmp").forEach { File(markerDir, it).writeText(ImportCommitMarker.HEADER) }
        assertTrue(File(markerDir, "zz.import.tmp").mkdir()) // a temporary that cannot be deleted is retained
        assertEquals(ImportRecoveryResult(retained = torn + listOf("other.import", "zz.import.tmp")), recovery().run())
        assertEquals(torn + listOf("other.import", "other.import.tmp", "zz.import.tmp"), markerNames())
        assertTrue(photo.isFile)
    }

    @Test fun `a discard that cannot delete a named photo or the attempt directory keeps the marker and reports it as retained`() {
        val blockers = listOf({ File(markerDir, "$id.parts").writeText("a file, not a directory") }, { photo.mkdirs() })
        blockers.forEachIndexed { case, block ->
            interrupted(); block()
            assertEquals(ImportRecoveryResult(retained = listOf("$id.import")), recovery().run(), "case $case")
            assertTrue(File(markerDir, "$id.import").isFile, "case $case")
            root.listFiles()!!.forEach { it.deleteRecursively() }
        }
    }

    @Test fun `an absent marker directory is empty, one that is not a directory throws, an aliased one keeps its files, and one below an alias is recovered`() {
        assertEquals(ImportRecoveryResult(), recovery().run())
        assertFailsWith<NotDirectoryException> { markerDir.writeText("a file, not a directory"); recovery().run() }
        val real = File(root, "holder/report-import").apply { mkdirs() }
        assertTrue(markerDir.delete() && alias(markerDir, real) == 0)
        interrupted(); File(real, "$id.parts").mkdir() // an empty attempt directory behind the alias
        assertEquals(ImportRecoveryResult(retained = listOf("$id.import")), recovery().run())
        assertEquals(listOf("$id.import", "$id.parts"), real.list()!!.sorted())
        val above = File(root, "above").also { assertEquals(0, alias(it, real.parentFile)) } // a plain marker directory below an alias
        assertEquals(ImportRecoveryResult(discarded = listOf(id)), ImportCommitRecovery(f.db, mediaRoot, File(above, "report-import")).run())
        assertEquals(emptyList(), real.list()!!.toList())
    }
}
