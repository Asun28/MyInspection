package nz.myinspection.core.application

import java.io.File
import java.nio.file.Files
import kotlin.test.*
import nz.myinspection.core.application.RecoveryStatus.*
import nz.myinspection.core.application.RestoreEnd.*

/** The next start ends with [data], and nothing else is left. If [case] names a rename without a sync, the start syncs the folder that got the file before the other one. */
internal fun SwapFixture.endsWith(end: RestoreEnd, data: Map<String, String>, task: RestoreSwap, case: String) {
    val (to, from) = (unsynced - setOf(journal, journal.parentFile)).partition { File(it, case.substringAfterLast("rename ")).exists() }
    assertEquals(COMPLETED, start(task::run), case)
    if (to.isNotEmpty() && from.isNotEmpty()) assertTrue(log.indexOf("sync ${to.single().name}") < log.indexOf("sync ${from.single().name}"), case)
    assertEquals(listOf(end, false, data, listOf(end.name), emptyMap<String, String>()), listOf(task.end, task.filesStay, live(), journal.list()!!.toList(), texts(journal)), case)
    assertEquals(emptySet(), unsynced, case)
}

/** Runs [work], a start or a request, once without a fault, and then a new phone for each fault at each operation. A read changes nothing, so only a failure is tried at it. */
internal fun everyFault(prepare: SwapFixture.() -> Unit, swap: SwapFixture.() -> RestoreSwap, work: SwapFixture.(RestoreSwap) -> Any = { it.run() }, then: SwapFixture.(Any?, RestoreSwap, String) -> Unit) {
    val names = SwapFixture().use { phone -> phone.prepare(); phone.swap().let { phone.start { phone.work(it) } }; phone.log.toList() }
    for (fault in listOf(null) + Fault.entries) for (at in if (fault == null) 0..0 else 1..names.size) {
        if (fault in setOf(Fault.PROCESS_ENDS, Fault.FAILS_AFTER_ITS_WORK) && names[at - 1] == READ) continue
        SwapFixture().use { phone ->
            phone.prepare(); phone.fault = fault; phone.at = at
            val task = phone.swap(); val result = phone.start { phone.work(task) }; phone.fault = null
            if (result == COMPLETED) assertEquals(emptySet(), phone.unsynced, "a start that returns has synced each rename")
            phone.then(result, task, "$fault at $at, ${names.getOrNull(at - 1)}")
        }
    }
}

class RestoreBackTest {
    /** A failure keeps the app closed, except a failed deletion after the end. */
    private fun statusOf(case: String) = if ("PROCESS_ENDS" in case) null else if ("FAIL" in case && "delete" !in case) RecoveryStatus.PENDING else COMPLETED
    private fun SwapFixture.swap() = RestoreSwap(database, media, journal, disk, { fail("a way back needs no space") }, { fail("a way back checks nothing") }, emptyList())
    /** A swap that ended after [steps] of its changes. After the last one the new database has side files of its own. Returns the last rename. */
    private fun SwapFixture.begun(steps: Int): Pair<File, File>? {
        prepare(run)
        val sides = SIDE_FILES.map { File(database.path + it) }
        val renames = (sides + database + media).map { it to File(old, it.name) } + listOf(database, media).map { File(run, it.name) to it }
        if (steps > 0) old.mkdirs()
        for ((from, to) in renames.take(maxOf(steps - 1, 0))) Files.move(from.toPath(), to.toPath())
        if (steps > renames.size + 1) sides.forEach { write(it, "of the new database") }
        return renames.take(maxOf(steps - 1, 0)).lastOrNull()
    }

    @Test fun `a start puts the old data back from each state that a swap can leave`() {
        for (steps in 0..9) SwapFixture().use { phone ->
            val last = phone.begun(steps)
            phone.unsynced += listOfNotNull(phone.journal.parentFile, phone.journal, last?.first?.parentFile, last?.second?.parentFile)
            repeat(2) { phone.endsWith(NOT_RESTORED, OLD_DATA, phone.swap(), "$steps steps, start $it, rename ${last?.first?.name}") }
        }
        SwapFixture().use { phone -> phone.begun(9); phone.old.listFiles()!!.forEach { it.deleteRecursively() }; phone.endsWith(NOT_RESTORED, OTHER_DATA, phone.swap(), "no old data") }
        SwapFixture().use { phone -> phone.begun(0); File(phone.run, "media").deleteRecursively(); phone.endsWith(NOT_RESTORED, OLD_DATA, phone.swap(), "half a backup"); assertFalse("sync old" in phone.log, "a folder that is absent is not synced") }
        SwapFixture().use { phone -> val task = phone.swap(); assertEquals(listOf(COMPLETED, null, listOf(READ)), listOf(phone.start(task::run), task.end, phone.log), "no restore") }
    }

    @Test fun `the way back can end or fail at each operation, and the next start finishes it`(): Unit = everyFault({ begun(9) }, { swap() }) { status, task, case ->
        assertEquals(statusOf(case), status, case); if (status == COMPLETED) assertEquals(NOT_RESTORED to OLD_DATA, task.end to live(), case)
        if ("AFTER" in case && "delete" in case) assertEquals(emptyMap(), texts(journal), "one failed deletion does not stop the others, $case")
        endsWith(NOT_RESTORED, OLD_DATA, swap(), case)
    }

    @Test fun `after the end the new data stays, and a failed deletion does not keep the app closed`() {
        everyFault({ begun(8); Files.move(run.toPath(), File(journal, "RESTORED").toPath()) }, { swap() }) { status, task, case ->
            assertEquals(statusOf(case), status, case)
            if (status == COMPLETED) { assertEquals(RESTORED, task.end, case); assertTrue("AFTER" in case || task.filesStay == ("FAIL" in case), case) }
            assertEquals(NEW_DATA, live(), case); endsWith(RESTORED, NEW_DATA, swap(), case)
        }
        SwapFixture().use { phone -> phone.write(File(phone.journal, "RESTORED"), ""); val task = phone.swap(); assertEquals(COMPLETED to true, phone.start(task::run) to task.filesStay, "an end folder that cannot be listed") }
    }
}
