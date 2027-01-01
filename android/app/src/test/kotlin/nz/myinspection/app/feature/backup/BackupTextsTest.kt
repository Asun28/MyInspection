package nz.myinspection.app.feature.backup

import kotlin.test.*
import nz.myinspection.app.export.backup.BackupOutcome
import nz.myinspection.app.export.backup.BackupPhase

/** The words that the owner approved. A change of a text changes this table too. */
class BackupTextsTest {
    @Test fun `each outcome has its text and its one recovery`() {
        val again = "Try again"; val folder = "Choose another folder"
        assertEquals(listOf(
            BackupOutcome.VERIFIED to ("Encrypted backup verified" to null),
            BackupOutcome.INTERRUPTED to ("The backup was interrupted" to again),
            BackupOutcome.PROVIDER_UNAVAILABLE to ("Backup provider unavailable" to again),
            BackupOutcome.ACCESS_DENIED to ("The app was not allowed to use the backup file" to folder),
            BackupOutcome.DESTINATION_FULL to ("Not enough space for the backup in the folder you chose" to folder),
            BackupOutcome.DOCUMENT_NOT_EMPTY to ("The file you chose already has content, so the app did not change it" to again),
            BackupOutcome.CHECK_FAILED to ("The backup did not pass the check" to again),
            BackupOutcome.DATA_NOT_READ to ("The app could not copy its data. This device may be full" to again),
            BackupOutcome.FILES_MISSING to ("Photo or audio files are missing on this device, so the backup would not be complete" to again),
            BackupOutcome.DATABASE_DAMAGED to ("The data on this device did not pass the check. Keep your earlier backups" to again),
            BackupOutcome.NOT_STARTED to ("The backup did not start. Another backup may be running" to again),
            BackupOutcome.UNEXPECTED to ("The backup stopped because of an error in the app" to again),
        ), BackupOutcome.entries.map { it to (BackupTexts.outcome(it) to BackupTexts.recovery(it)) })
    }

    @Test fun `the form says what is wrong and that nobody recovers the password`() {
        assertEquals(listOf("Enter a password", "The two passwords are different"), PasswordProblem.entries.map(BackupTexts::problem))
        assertEquals(listOf("Back up now", "Choose destination", "There is no password recovery", "Backup password", "Repeat the password"),
            listOf(BackupTexts.BACK_UP, BackupTexts.CHOOSE, BackupTexts.NO_RECOVERY, BackupTexts.FIRST_ENTRY, BackupTexts.SECOND_ENTRY))
        assertEquals(listOf("Discard the password?", "The password that you entered on this page will be lost.", "Discard password"),
            listOf(BackupTexts.DISCARD_QUESTION, BackupTexts.DISCARD_LOSS, BackupTexts.DISCARD))
    }

    @Test fun `each phase has the word of the design, and what stays is named`() {
        assertEquals("Preparing, Encrypting, Writing, Verifying", BackupPhase.entries.joinToString(transform = BackupTexts::phase))
        for ((name, shown) in listOf("a.mibk" to "a.mibk", null to "the file you chose", " " to "the file you chose")) for ((outcome, advice) in listOf(BackupOutcome.CHECK_FAILED to "Delete it yourself if you do not need it", BackupOutcome.INTERRUPTED to "Keep the file until a new backup is verified, because it can be your last good backup"))
            assertEquals("The app could not confirm that $shown is a complete backup. It does not delete the file. $advice", BackupTexts.unfinished(name, outcome))
        assertEquals(listOf("A private copy of your data may still be in the app. The next backup tries to delete it", "Backups", "Backup in progress"),
            listOf(BackupTexts.FILES_STAY, BackupTexts.NOTIFICATION_CHANNEL, BackupTexts.NOTIFICATION))
    }
}
