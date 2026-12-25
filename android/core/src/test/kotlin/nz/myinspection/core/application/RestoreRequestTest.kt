package nz.myinspection.core.application

import java.io.File
import kotlin.test.*
import nz.myinspection.core.application.RestoreEnd.NOT_RESTORED
import nz.myinspection.core.application.RestoreEnd.RESTORED
import nz.myinspection.core.application.RestoreRequest.*

internal val SwapFixture.staging get() = File(root, "no_backup/staging/restore")

class RestoreRequestTest {
    private fun SwapFixture.ask(swap: RestoreSwap = swap()) = StagingFolder.claim(staging)!!.use { swap.request(it) }
    /** An unpacked backup, and what an earlier restore left because it could not be deleted. */
    private val unpacked: SwapFixture.() -> Unit = { prepare(staging); write(File(journal, "NOT_RESTORED/waste"), "waste") }

    @Test fun `a request stands or it is not there, wherever the process ends or an operation fails`() = everyFault(unpacked, { swap() }, { ask(it) }) { answer, _, case ->
        val ready = File(journal, "ready"); val there = ready.exists(); val renaming = log.dropWhile { it != "sync restore-journal" }.size > 1
        val unsure = "ALL_FAIL" in case && renaming // The rename may have worked, and no read can tell.
        assertEquals(if ("PROCESS_ENDS" in case) null else if (there || unsure) STANDS else NOT_ASKED, answer, case)
        assertEquals(listOf(NEW_DATA - OTHER_DATA.keys), listOf(ready, staging).filter { it.exists() }.map { folder -> texts(folder).mapKeys { (if ("media" in it.key) "files/" else "databases/") + it.key } }, "$case: whole, in one place")
        assertEquals(OLD_DATA, live(), case)
        if (there) assertEquals(listOf("ready"), journal.list()!!.toList(), "$case: no earlier end beside it")
        if ("null" in case) { assertEquals(STANDS, answer, "without a fault"); assertEquals(listOf("delete waste", "delete NOT_RESTORED", "sync no_backup", "sync restore-journal", "rename restore", "sync restore-journal", "sync staging"), log.filter { it != READ }) }
        val earlier = if (File(journal, "NOT_RESTORED").exists()) NOT_RESTORED else null; val next = swap(); assertEquals(RecoveryStatus.COMPLETED, start(next::run), case)
        if (there) assertEquals(listOf("sync no_backup", "sync restore-journal", "sync staging"), log.takeWhile { it != "rename ready" }.filter { it != READ }, "$case: the folder that got the data is synced first")
        assertEquals(if (there) RESTORED to NEW_DATA else earlier to OLD_DATA, next.end to live(), case); assertFalse(staging.exists(), case)
    }

    @Test fun `a second restore waits until the first one has ended`() {
        for (first in listOf("ready", "run")) SwapFixture().use { phone ->
            phone.prepare(File(phone.journal, first)); phone.write(File(phone.staging, "myinspection.db"), "second")
            assertEquals(EARLIER_RESTORE, phone.ask(phone.swap(space = 0)), "also without the free space"); assertEquals("second", File(phone.staging, "myinspection.db").readText())
            val end = if (first == "ready") RESTORED to NEW_DATA else NOT_RESTORED to OLD_DATA
            phone.endsWith(end.first, end.second, phone.swap(), first)
            phone.prepare(phone.staging); assertEquals(LOW_STORAGE to listOf(end.first.name), phone.ask(phone.swap(space = 0)) to phone.journal.list()!!.toList(), "a refused request keeps the end")
            val second = phone.swap(); assertEquals(STANDS, phone.ask()); phone.endsWith(RESTORED, NEW_DATA, second, "the second after $first")
            phone.fault = Fault.ALL_FAIL_FROM_HERE; phone.at = 1; assertEquals(false to RESTORED, second.forgetEnd() to second.end, "the end stays"); phone.fault = null
            assertTrue(second.forgetEnd()); assertEquals(null to emptyList<String>(), second.end to phone.journal.list()!!.toList())
        }
    }

    @Test fun `without the free space nothing is asked`(): Unit = SwapFixture().use { phone ->
        phone.prepare(phone.staging); assertEquals(LOW_STORAGE, phone.ask(phone.swap(space = 512L * 1024 * 1024 - 1))); assertEquals(NOT_ASKED, phone.ask(phone.swap(space = -1)), "no answer"); assertFalse(phone.journal.exists())
        assertEquals(STANDS, phone.ask()) // the first request of a phone also makes the folder
    }

    @Test fun `each start deletes the leftovers of a restore and of a backup, and nothing beside them`(): Unit = SwapFixture().use { phone ->
        val marker = phone.write(File(phone.staging.parentFile, "report-import/m.import"), "marker")
        phone.prepare(phone.staging); phone.prepare(File(phone.staging.parentFile, "backup"))
        val whole = phone.texts(phone.root); phone.fault = Fault.FAILS; phone.at = 1; assertEquals(RecoveryStatus.PENDING to whole, phone.start(phone.swap()::run) to phone.texts(phone.root), "a start that keeps the app closed deletes nothing")
        phone.fault = Fault.ALL_FAIL_FROM_HERE; phone.at = 2 // the read of the journal folder works, each deletion fails
        val first = phone.swap(); assertEquals(RecoveryStatus.COMPLETED to true, phone.start(first::run) to first.filesStay)
        phone.fault = null; val next = phone.swap()
        StagingFolder.claim(phone.staging)!!.use { assertEquals(RecoveryStatus.COMPLETED to true, phone.start(next::run) to next.filesStay, "another run holds the folder") }
        assertFalse(File(phone.staging.parentFile, "backup").exists(), "the other folder goes")
        assertEquals(RecoveryStatus.COMPLETED to false, phone.start(next::run) to next.filesStay)
        assertEquals(listOf(marker), phone.staging.parentFile.walk().filter { it.isFile }.toList()); assertEquals(OLD_DATA, phone.live())
    }
}
