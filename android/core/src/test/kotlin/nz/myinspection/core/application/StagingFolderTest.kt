package nz.myinspection.core.application

import java.io.*
import java.nio.file.Files
import kotlin.test.*
import org.testng.SkipException

class StagingFolderTest {
    private lateinit var root: File
    private lateinit var folder: File
    @BeforeTest fun setUp() { root = Files.createTempDirectory("staging-").toFile(); folder = File(root, "staging") }
    @AfterTest fun tearDown() { root.deleteRecursively() }
    private fun write(file: File) = file.apply { parentFile.mkdirs() }.writeText("private")
    private fun files() = root.walk().filter { it.isFile }.map { it.relativeTo(root).invariantSeparatorsPath }.toSet()
    private fun link(at: File, to: File) {
        at.parentFile.mkdirs()
        val made = if (File.separatorChar == '/') runCatching { Files.createSymbolicLink(at.toPath(), to.toPath()) }.isSuccess else ProcessBuilder("cmd", "/c", "mklink", "/J", at.path, to.path).start().waitFor() == 0
        if (!made) throw SkipException("this system refuses a link to a folder")
    }

    @Test fun `work starts in an empty folder and only its success keeps the files`(): Unit = StagingFolder.claim(folder)!!.use { staging ->
        write(File(folder, "a/old.jpg"))
        assertEquals(3, staging.fill { assertEquals(emptyList(), it.list()!!.toList()); write(File(it, "a/new.jpg")); 3 })
        assertEquals(setOf("staging/a/new.jpg"), files())
        for (failure in listOf(IOException(), IllegalStateException(), OutOfMemoryError())) {
            val thrown = assertFails { staging.fill { write(File(it, "a/new.jpg")); throw failure } }
            assertSame(failure, thrown); assertEquals(0, thrown.suppressed.size); assertFalse(folder.exists(), "$failure leaves files")
        }
    }

    @Test fun `a link is deleted and what it points to stays`(): Unit = StagingFolder.claim(folder)!!.use { staging ->
        write(File(root, "media/a.jpg"))
        for (link in listOf(File(folder, "a/media"), folder)) {
            link(link, File(root, "media"))
            assertTrue(staging.clear()); assertFalse(folder.exists()); assertEquals(setOf("media/a.jpg"), files())
        }
    }

    @Test fun `a link in the parents leads to the same claim, also to a folder that does not exist yet`() {
        File(root, "real").mkdirs(); link(File(root, "alias"), File(root, "real"))
        for (name in listOf("staging", "later/staging")) StagingFolder.claim(File(root, "real/$name"))!!.use { assertNull(StagingFolder.claim(File(root, "alias/$name")), name) }
        File(root, "real").deleteRecursively(); assertFailsWith<IOException>("a link to nothing") { StagingFolder.claim(File(root, "alias/staging")) }
    }

    @Test fun `a file that cannot be deleted is reported and stops the next work`(): Unit = StagingFolder.claim(folder) { if (it.endsWith("b.jpg")) throw IOException() else Files.delete(it) }!!.use { staging ->
        val thrown = assertFailsWith<IllegalStateException> { staging.fill { dir -> listOf("a", "b", "c").forEach { write(File(dir, "$it.jpg")) }; error("stop") } }
        assertIs<IOException>(thrown.suppressed.singleOrNull())
        assertEquals(false to setOf("staging/b.jpg"), staging.clear() to files())
        assertFailsWith<IOException> { staging.fill { fail("the work ran") } }
    }

    @Test fun `one run holds the folder until it closes`() {
        val first = StagingFolder.claim(folder)!!
        for (name in listOf("x/../staging", "staging/.")) assertNull(StagingFolder.claim(File(root, name)), name)
        val waiting = listOf({ first.clear() }, { first.close() }).map { call -> Thread { runCatching { call() } } }
        first.fill {
            for (call in listOf({ first.close() }, { first.clear() }, { first.fill { } })) assertFailsWith<IllegalStateException> { call() }
            if (File(root, "STAGING").exists()) assertNull(StagingFolder.claim(File(root, "STAGING")), "one folder for this file system")
            waiting.forEach { it.start() }; waiting.forEach { it.join(200) }
            assertTrue(waiting.all { it.isAlive }, "a call from another thread waits for the work"); assertNull(StagingFolder.claim(folder))
        }
        waiting.forEach { it.join() }; val second = assertNotNull(StagingFolder.claim(folder)); second.fill { write(File(it, "a.jpg")) }
        first.close(); assertNull(StagingFolder.claim(folder)); assertFailsWith<IllegalStateException> { first.clear() }
        assertEquals(setOf("staging/a.jpg"), files()); second.close()
    }
}
