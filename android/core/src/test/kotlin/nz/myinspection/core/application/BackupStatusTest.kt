package nz.myinspection.core.application

import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.media.archive.MediaArchiveDbFixture
import kotlin.test.*

/** The backup status of the assembly on real SQLite. The clock of the fixture stands at NOW. */
class BackupStatusTest {
    private lateinit var fixture: MediaArchiveDbFixture
    private lateinit var assembly: ApplicationAssembly

    @BeforeTest fun setUp() {
        fixture = MediaArchiveDbFixture()
        assembly = assertIs<AssemblyResult.Ready>(
            ApplicationAssembly.assemble(emptyList(), { fixture.db }, fixture.clock, fixture.uuid)).assembly
    }

    @AfterTest fun tearDown() = fixture.close()

    private fun last() = assembly.backupStatus().lastVerified()

    @Test fun `without a receipt there is no verified backup`(): Unit = assertNull(last())

    @Test fun `the latest verification counts, not the latest start or id, and it brings the number of its own photo files`() {
        fixture.insertReceipt("c", verifiedAt = NOW - 30, exportedAt = NOW - 35)
        fixture.insertEntry("c", "photos/p/1.jpg")
        fixture.insertReceipt("b", verifiedAt = NOW - 10, exportedAt = NOW - 90)
        for (path in listOf("photos/p/1.jpg", "photos/p/2.jpg", "audio/photos/1.m4a", "configs/rules.json", "db.sqlite"))
            fixture.insertEntry("b", path)
        fixture.insertReceipt("a", verifiedAt = NOW - 20, exportedAt = NOW - 25)
        assertEquals(VerifiedBackup("b", verifiedAtMs = NOW - 10, archiveStartedAtMs = NOW - 90, photoFiles = 2), last())
        fixture.insertReceipt("b2", verifiedAt = NOW - 10, exportedAt = NOW - 90)
        assertEquals("b2", last()?.receiptId, "of two equal verification times the greater id counts")
    }

    @Test fun `a property backup, a revoked one and one after the clock do not count, alone or beside an older full backup`() {
        fixture.insertReceipt("property", verifiedAt = NOW - 3, scopeKind = "property", propertyId = "p")
        fixture.insertReceipt("revoked", verifiedAt = NOW - 2, revokedAt = NOW - 1)
        fixture.insertReceipt("future", verifiedAt = NOW + 1)
        assertNull(last())
        fixture.insertReceipt("full", verifiedAt = NOW - 40)
        assertEquals("full", last()?.receiptId)
        fixture.insertReceipt("now", verifiedAt = NOW)
        assertEquals("now", last()?.receiptId, "a verification at the time of the clock counts")
    }
}
