package nz.myinspection.app.feature.backup

import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.test.*
import nz.myinspection.app.export.backup.*
import nz.myinspection.app.feature.settings.defaults.CaptureDefaultsStoreTest
import nz.myinspection.core.application.*

class BackupHealthTest {
    private val health = BackupHealth(ZoneId.of("Pacific/Auckland"))
    private val nine = 1_798_531_500_000 // 29 December 2026, 21:05 in New Zealand
    private val verified = VerifiedBackup("r", nine, nine - 60_000, 340)
    private fun store() = BackupDetailsStore(CaptureDefaultsStoreTest().preferences(mutableMapOf(), succeed = true))
    private fun last(details: BackupDetails?, backup: VerifiedBackup? = verified): List<String> {
        val store = store(); details?.let(store::write)
        return health.lastVerified(readLastBackup({ backup }, store))
    }

    @Test fun `the last verified backup shows its time, its scope, the time of its data, its counts and its file`() {
        val device = Locale.getDefault()
        try {
            for (language in listOf(device, Locale.forLanguageTag("ar-EG-u-nu-arab"))) {
                Locale.setDefault(language)
                assertEquals(listOf("29 December 2026, 21:05", "All app data", "Data up to 29 December 2026, 09:05", "7 inspections, 340 photo files", "File: a.mibk"),
                    last(BackupDetails("r", nine - 12 * 3_600_000, 7, "a.mibk")))
            }
        } finally { Locale.setDefault(device) }
        for ((number, shown) in listOf(1 to "1 inspection, 1 photo file", 0 to "0 inspections, 0 photo files"))
            assertEquals(shown, last(BackupDetails("r", nine, number, null), verified.copy(photoFiles = number)).last())
        for (other in listOf(null, BackupDetails("another", nine, 7, "a.mibk"))) assertEquals(listOf("29 December 2026, 21:05", "All app data", "340 photo files"), last(other))
        assertEquals("7 inspections, 340 photo files", last(BackupDetails("r", nine, 7, " ")).last())
        // Summer time ends at 14:00 UTC, so the clock shows 02:30 twice.
        for (moment in listOf("2026-04-04T13:30:00Z", "2026-04-04T14:30:00Z"))
            assertEquals("5 April 2026, 02:30", last(null, verified.copy(verifiedAtMs = Instant.parse(moment).toEpochMilli())).first())
    }

    @Test fun `no backup and a failed read have different texts`() {
        for (details in listOf(null, BackupDetails("r", nine, 7, "a.mibk"))) assertEquals(listOf("No verified backup yet"), last(details, backup = null))
        assertEquals(listOf("Couldn’t read the record of the last verified backup. This did not check the backup file itself."),
            health.lastVerified(readLastBackup({ error("disk") }, store())))
    }

    @Test fun `the page has one action, and none while a backup runs`() {
        fun action(phase: BackupPhase?, outcome: BackupOutcome?) = health.action(BackupRun.State(phase, 0, outcome?.let { BackupAttempt(nine, null, it) }))
        for (phase in BackupPhase.entries) assertNull(action(phase, BackupOutcome.INTERRUPTED))
        assertEquals(listOf("Back up now", "Back up now", "Try again", "Choose another folder"),
            listOf(null, BackupOutcome.VERIFIED, BackupOutcome.INTERRUPTED, BackupOutcome.DESTINATION_FULL).map { action(null, it) })
    }

    @Test fun `the latest attempt shows its phase while it runs, and then its end and what stays`() {
        fun lines(phase: BackupPhase?, attempt: BackupAttempt?) = health.latestAttempt(BackupRun.State(phase, 5, attempt))
        val attempt = BackupAttempt(nine, "a.mibk"); val started = "Started 29 December 2026, 21:05"
        assertEquals(listOf("No record of a backup attempt"), lines(null, null))
        assertEquals(listOf("Writing", started), lines(BackupPhase.WRITING, attempt))
        assertEquals(listOf("The backup was interrupted", started, BackupTexts.unfinished("a.mibk", BackupOutcome.INTERRUPTED), BackupTexts.FILES_STAY), lines(null, attempt))
        for (outcome in BackupOutcome.entries - BackupOutcome.VERIFIED) // the receipt is stored before the end, so without a known end the file can be the last good backup
            assertEquals(outcome !in listOf(BackupOutcome.INTERRUPTED, BackupOutcome.UNEXPECTED), "Delete it yourself" in lines(null, BackupAttempt(nine, "a.mibk", outcome))[2], outcome.name)
        assertEquals(listOf("Encrypted backup verified", started), lines(null, BackupAttempt(nine, "a.mibk", BackupOutcome.VERIFIED, unfinished = false, filesStay = false)))
        fun untouched(outcome: BackupOutcome) = lines(null, BackupAttempt(nine, "a.mibk", outcome, unfinished = false, filesStay = false)).drop(2)
        for (outcome in BackupOutcome.entries - BackupOutcome.VERIFIED - BackupOutcome.DOCUMENT_NOT_EMPTY)
            assertEquals(listOf("The app has no record that this attempt wrote to a.mibk. If that file is empty, you can delete it"), untouched(outcome), outcome.name)
        assertEquals(emptyList(), untouched(BackupOutcome.DOCUMENT_NOT_EMPTY))
    }
}
