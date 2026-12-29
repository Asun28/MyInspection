package nz.myinspection.core.application

import java.io.*
import java.nio.file.Files
import kotlin.test.*
import nz.myinspection.core.backup.format.*
import nz.myinspection.core.db.*
import nz.myinspection.core.media.archive.ArchiveIdentity

/** A backup file that the app wrote, checked beside the live data. The staging folder is in the folder of the live data. */
class RestoreFilesTest {
    private lateinit var live: DataFixture; private lateinit var backup: DataFixture; private lateinit var archive: ByteArray
    private lateinit var assembly: ApplicationAssembly; private lateinit var staging: StagingFolder
    private var stuck = false
    private val ready = CheckedBackup.Ready(DataFixture.NOW, backup = RestoreNumbers(2, 2, 2), live = RestoreNumbers(4, 4, 1))
    @BeforeTest fun setUp() {
        live = DataFixture(); backup = DataFixture(); stuck = false
        for (version in 1L..2) backup.photo(version, "new jpeg $version")
        val store = FullBackupTest.MemoryStore(); backup.assembly.fullBackup().run(backup.files, store, ArchiveIdentity("SAF", "provider", "a.mibk", null), TEST_PASSPHRASE, "1.0"); archive = store.bytes
        val (archived, shared, second, audio) = (1L..4).map { live.photo(it, "live jpeg $it") }
        live.execute("INSERT INTO local_asset_state VALUES ('$archived', 'hash', 1, 'ARCHIVED', 1, 'a test')")
        for ((from, to) in listOf(second to shared, audio to "audio/p/i/a.m4a")) live.execute("UPDATE photo SET rel_path = '$to' WHERE rel_path = '$from'")
        File(live.root, "settings").writeText("a setting")
        assembly = assertIs<AssemblyResult.Ready>(ApplicationAssembly.assemble(emptyList(), { live.db }, ClockMs { 9 }, Uuid7Generator())).assembly // Its time is not the one of the backup.
        staging = StagingFolder.claim(File(live.root, "restore")) { if (stuck && it.endsWith("myinspection.db")) throw IOException() else Files.delete(it) }!!
    }
    @AfterTest fun tearDown() { staging.close(); live.close(); backup.close() }
    private fun files(claim: () -> StagingFolder?) = assembly.restoreFiles(claim, { Long.MAX_VALUE }, {}, ::openAsTheApp)
    /** The hash of each file beside the staging folder: the database, the photos and the setting. */
    private fun liveFiles() = live.root.walk().filter { it.isFile && !it.startsWith(staging.folder) }.associate { it.relativeTo(live.root).path to sha256Of(it.readBytes()) }
    private fun check(bytes: ByteArray = archive, passphrase: CharArray = TEST_PASSPHRASE): CheckedBackup {
        val before = liveFiles()
        return files { staging }.check(bytes.inputStream(), passphrase).also { assertEquals(before, liveFiles(), "the live files") }
    }

    @Test fun `the numbers of a backup stand beside the live ones, and the check changes no live file`() {
        assertEquals(6, liveFiles().size, "the database, four photos and the setting")
        assertEquals(ready, check()); assertIs<GatedWrite.Done<Unit>>(assembly.gatedWrite {}, "the app writes on")
    }

    @Test fun `a backup that the app cannot use gives its reason, and says if files of it stay`() {
        assertEquals(CheckedBackup.Refused(RestoreRefusal.PASSWORD_NOT_ACCEPTED, filesStay = false), check(passphrase = "wrong".toCharArray()))
        val newer = backup.files.database.readBytes().also { it[63] = 99 } // the version of the schema
        val bytes = ByteArrayOutputStream().also { BackupWriter.writeWith(it, TEST_PASSPHRASE, BackupScope.Full, 5L, "1.0", listOf(sourceFile("db.sqlite", newer)), TEST_ITERATIONS) }.toByteArray()
        for (stays in listOf(false, true)) { stuck = stays; assertEquals(CheckedBackup.Unusable(DatabaseCheck.NewerApp, filesStay = stays) to stays, check(bytes) to staging.folder.exists()) }
        assertEquals(CheckedBackup.Refused(RestoreRefusal.WRITE_FAILED, filesStay = true), check(), "the file still stays, so nothing is unpacked beside it")
        stuck = false; assertEquals(ready, check(), "the next check deletes what stayed"); assertEquals(setOf("myinspection.db", "media"), staging.folder.list()!!.toSet())
        assertFailsWith<IllegalStateException> { files { null }.check(archive.inputStream(), TEST_PASSPHRASE) }
    }
}
