package nz.myinspection.app.feature.restore

import kotlin.test.*
import nz.myinspection.app.feature.restore.RestoreProblem.*
import nz.myinspection.core.application.*

class RestoreTextsTest {
    @Test fun `each problem has its own text and one next step`() {
        val password = "Enter the password again"; val file = "Choose another backup"; val again = "Try again"
        assertEquals(mapOf(
            PASSWORD_NOT_ACCEPTED to ("The app could not open this backup. The password is wrong or the file is damaged" to password),
            DAMAGED to ("This backup file is damaged or not complete" to file),
            NOT_A_FULL_BACKUP to ("This backup version or scope is not supported. It does not hold all app data" to file),
            NOT_SUPPORTED to ("This backup version or scope is not supported, or the file is not a backup" to file),
            TOO_MANY_FILES to ("This backup holds more files than the app can restore" to file),
            LOW_STORAGE to ("This device does not have enough free space for the restore. Free up space first" to again),
            SOURCE_UNAVAILABLE to ("Backup provider unavailable" to again),
            WRITE_FAILED to ("The app could not store the data of the backup on this device" to again),
            NEWER_APP to ("This backup version or scope is not supported. A newer version of the app may have made it. Update the app or choose another backup" to file),
            DATA_REFUSED to ("This backup version or scope is not supported, or its data did not pass the check" to file),
            NOT_CHECKED to ("The app could not check the data in this backup. This device may be full" to again),
            STILL_WRITING to ("The app is still working on your data, for example on a backup. Wait until that is finished" to again),
            NOT_ASKED to ("The app could not prepare the restore" to again),
            UNEXPECTED to ("The restore stopped because of an unexpected error" to again),
        ), RestoreProblem.entries.associateWith { it.text to it.next.label })
        assertEquals("Your data on this device is unchanged", RestoreTexts.UNCHANGED)
        assertEquals("Private files of a backup may still be in the app. The app tries to delete them when it starts again", RestoreTexts.FILES_STAY)
    }

    @Test fun `beside a problem the page says that the data is unchanged, and files that stay have their line also without one`() {
        assertEquals(listOf(emptyList(), listOf(DAMAGED.text, RestoreTexts.UNCHANGED), listOf(RestoreTexts.FILES_STAY), listOf(DAMAGED.text, RestoreTexts.UNCHANGED, RestoreTexts.FILES_STAY)),
            listOf(null to false, DAMAGED to false, null to true, DAMAGED to true).map { (problem, stay) -> RestoreTexts.closed(problem, stay) })
        assertEquals(listOf("File: a.mibk") + List(2) { "The file you chose has no name" }, listOf("a.mibk", null, " ").map(RestoreTexts::document))
    }

    @Test fun `each answer of the unpack, the check and the request has its problem, and a good one has none`() {
        assertEquals(RestoreRefusal.entries.map { it.name }, RestoreRefusal.entries.map { it.problem().name })
        assertEquals(listOf(null, NEWER_APP, DATA_REFUSED, NOT_CHECKED),
            listOf(DatabaseCheck.Complete(1, 0, 2, 1), DatabaseCheck.NewerApp, DatabaseCheck.Incomplete, DatabaseCheck.NotChecked).map { it.problem() })
        assertEquals(mapOf(null to STILL_WRITING, RestoreRequest.STANDS to null, RestoreRequest.EARLIER_RESTORE to null, RestoreRequest.LOW_STORAGE to LOW_STORAGE, RestoreRequest.NOT_ASKED to NOT_ASKED),
            (listOf(null) + RestoreRequest.entries).associateWith(::requestProblem))
    }

    @Test fun `each end of a restore says which data the app has now`() {
        assertEquals(mapOf(
            RestoreEnd.RESTORED to ("Backup restored" to "The app now has the data of the backup. Settings are not in a backup, so they are as before"),
            RestoreEnd.NOT_RESTORED to ("Current data restored safely" to "The backup was not restored. The app has the same data as before. You can start the restore again"),
            RestoreEnd.LOW_STORAGE to ("Current data restored safely" to "The backup was not restored, because this device did not have enough free space. Free up space, then start the restore again"),
            null to ("Nothing was restored" to "The app has the same data as before. You can start the restore again"),
        ), (RestoreEnd.entries + null).associateWith(RestoreTexts::end))
        assertEquals("Private files that the app no longer uses may still be in it. The app tries to delete them when it starts again", RestoreTexts.UNUSED_FILES_STAY)
    }
}
