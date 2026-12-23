package nz.myinspection.core.application

import java.io.*
import java.nio.file.*
import kotlin.test.*
import nz.myinspection.core.application.RestoreRefusal.*
import nz.myinspection.core.backup.format.*

class RestorePackageTest {
    private lateinit var folder: File
    private lateinit var staging: StagingFolder
    private var sync: (File) -> Unit = {}; private var stuck = false; private val spare = 512L * 1024 * 1024
    private val deleted = mutableSetOf<String>() // each file that was in the folder when it was deleted
    @BeforeTest fun setUp() {
        folder = File(Files.createTempDirectory("restore-").toFile(), "restore"); sync = {}; stuck = false
        staging = StagingFolder.claim(folder) { if (Files.isRegularFile(it)) deleted += "${it.fileName}"; if (stuck && it.endsWith("myinspection.db")) throw IOException() else Files.delete(it) }!!
    }
    @AfterTest fun tearDown() { staging.close(); folder.parentFile.deleteRecursively() }
    private fun archive(photo: String? = "jpeg", scope: BackupScope = BackupScope.Full, audio: List<String> = emptyList()) = ByteArrayOutputStream().also { out ->
        val files = mapOf("db.sqlite" to "rows", "photos/p/i/a.jpg" to photo) + audio.associateWith { it }
        BackupWriter.writeWith(out, TEST_PASSPHRASE, scope, 5L, "1.0", files.mapNotNull { (path, text) -> text?.let { sourceFile(path, it.toByteArray(), "p".takeIf { path != "db.sqlite" }) } }, TEST_ITERATIONS)
    }.toByteArray()
    private fun manifest(vararg sizes: Pair<String, Long>) = BackupManifest.create(5L, "1.0", BackupScope.Full, sizes.map { (path, size) -> BackupFileEntry(path, size, "0".repeat(64)) }).toBytes()
    private fun unpack(archive: ByteArray, passphrase: CharArray = TEST_PASSPHRASE, limit: Int = 2, input: InputStream = archive.inputStream(), usable: () -> Long = { 2 * spare }): Unpacked {
        staging.clear(); deleted.clear(); File(folder, "media/old.jpg").apply { parentFile.mkdirs() }.writeText("of an earlier run")
        return unpackFullBackup(input, passphrase, staging, usable, { sync(it) }, limit)
    }
    private fun refused(reason: RestoreRefusal, result: Unpacked, vararg files: String) =
        assertEquals(listOf(Unpacked.Refused(reason, stuck), setOf("old.jpg", *files), stuck), listOf(result, deleted, folder.exists()))

    @Test fun `a full backup is unpacked and each folder is synced while no other run gets the folder`() {
        val synced = mutableListOf<String>()
        sync = { synced += it.relativeTo(folder.parentFile).invariantSeparatorsPath; assertNull(StagingFolder.claim(folder)) }
        val ready = assertIs<Unpacked.Ready>(unpack(archive()))
        assertEquals(listOf(5L, "1.0", File(folder, "myinspection.db"), File(folder, "media")), ready.run { listOf(manifest.createdAtMs, manifest.appVersion, database, media) })
        assertEquals(mapOf("myinspection.db" to "rows", "media/photos/p/i/a.jpg" to "jpeg"), folder.walk().filter { it.isFile }.associate { it.relativeTo(folder).invariantSeparatorsPath to it.readText() })
        assertEquals(listOf("restore/media/photos/p/i", "restore/media/photos/p", "restore/media/photos", "restore/media", "restore"), synced)
        assertEquals(emptyList(), assertIs<Unpacked.Ready>(unpack(archive(photo = null))).media.list()!!.toList())
    }

    @Test fun `each refusal has its own reason and leaves no file`() {
        val good = archive(); val long = archive((1..99_999).joinToString("")) // a photo of several blocks
        refused(PASSWORD_NOT_ACCEPTED, unpack(good, "wrong".toCharArray())); refused(PASSWORD_NOT_ACCEPTED, unpack(good.copyOf().also { it[BackupFormat.HEADER_BYTES - 1]++ }))
        refused(NOT_SUPPORTED, unpack("no backup".repeat(9).toByteArray()))
        refused(SOURCE_UNAVAILABLE, unpack(good, input = object : InputStream() { override fun read(): Int = throw IOException("unplugged") }))
        refused(NOT_A_FULL_BACKUP, unpack(archive(scope = BackupScope.Property("p"))))
        refused(TOO_MANY_FILES, unpack(good, limit = 1))
        for (usable in listOf(0, spare + 8199)) refused(LOW_STORAGE, unpack(good) { usable })
        assertIs<Unpacked.Ready>(unpack(good) { spare + 8200 })
        for (size in listOf(37 * spare / 2, Long.MAX_VALUE)) // more than nine tenths of the free space, and a sum that a Long cannot hold
            refused(LOW_STORAGE, unpack(buildArchive(manifest("db.sqlite" to 0, "audio/a" to size, "audio/b" to size / spare), emptyList()), limit = 3) { 20 * spare })
        refused(LOW_STORAGE, unpack(good) { if (File(folder, "myinspection.db").exists()) spare else 2 * spare }, "myinspection.db")
        refused(DAMAGED, unpack(long.copyOf(long.size - 1)), "myinspection.db", "a.jpg")
        val names = listOf("audio/A", "audio/a"); val pair = unpack(archive(audio = names), limit = 4)
        if (File(folder.parentFile.parentFile, folder.parentFile.name.uppercase()).exists()) refused(WRITE_FAILED, pair, "A") // the two names are one file here
        else assertEquals(names, names.map { File(assertIs<Unpacked.Ready>(pair).media, it).readText() })
        if (runCatching { File("a?").toPath() }.isFailure) refused(WRITE_FAILED, unpack(archive(audio = listOf("audio/a?")), limit = 3)) // Windows has no such name
        val bug = IllegalStateException() // thrown by the free space at the manifest and at each of the two files, then by the sync
        for (at in 1..4) { var calls = 0; val fail = { if (++calls == at) throw bug }; sync = { fail() }; assertSame(bug, assertFails("call $at") { unpack(good) { fail(); 2 * spare } }); assertFalse(folder.exists()) }
        sync = { throw IOException("sync failed") }; for (stays in listOf(true, false)) { stuck = stays; refused(WRITE_FAILED, unpack(good), "myinspection.db", "a.jpg") }
        val shortest = manifest("db.sqlite" to 0, BackupFormat.FILE_AREAS.minBy { it.length } + "1" to 0).size - manifest("db.sqlite" to 0).size
        assertEquals(BackupFormat.MAX_MANIFEST_BYTES / shortest, MAX_RESTORE_FILES, "what the format can hold")
    }
}
