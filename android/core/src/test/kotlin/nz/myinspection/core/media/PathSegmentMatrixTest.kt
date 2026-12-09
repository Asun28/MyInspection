package nz.myinspection.core.media

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.pdf.PdfArtifactPaths
import nz.myinspection.core.report.pdf.PdfExportQuality

/**
 * One legal and illegal segment matrix for both path objects, through public functions only. The test
 * passes on the two private guards and again on the shared guard, so the extraction keeps every verdict.
 */
class PathSegmentMatrixTest {
    private val legal = listOf("prop-1", "01890a5d-ac96-774b-bcce-b302099a8057", "a.b", "...", "a b")
    private val illegal = listOf("", " ", "\t", ".", "..", "a/b", "a\\b", "/", "\\")

    private fun photoSlots(seg: String) = listOf(
        listOf(seg, "insp-1", "photo-1"),
        listOf("prop-1", seg, "photo-1"),
        listOf("prop-1", "insp-1", seg),
    )

    private fun reportSlots(seg: String) = listOf(listOf(seg, "insp-1"), listOf("prop-1", seg))

    private fun report(p: String, i: String) =
        PdfArtifactPaths.reportRelPath(p, i, Audience.LANDLORD, PdfExportQuality.MEDIUM)

    @Test
    fun `a legal segment derives a photo path in every slot that both photo recognisers accept`() {
        for (seg in legal) for ((p, i, f) in photoSlots(seg)) {
            val path = MediaPaths.photoRelPath(p, i, f)
            assertTrue(MediaPaths.isPhotoRelPathShape(path), "shape refused [$seg] in $path")
            assertTrue(MediaPaths.isPhotoRelPathForProperty(path, p), "owner refused [$seg] in $path")
        }
    }

    @Test
    fun `an illegal segment is refused by photo derivation and both photo recognisers in every slot`() {
        for (seg in illegal) for ((p, i, f) in photoSlots(seg)) {
            assertFailsWith<IllegalArgumentException>("derived [$seg]") { MediaPaths.photoRelPath(p, i, f) }
            val path = "photos/$p/$i/$f.jpg"
            assertFalse(MediaPaths.isPhotoRelPathShape(path), "shape accepted [$seg] in $path")
            assertFalse(MediaPaths.isPhotoRelPathForProperty(path, p), "owner accepted [$seg] in $path")
        }
    }

    @Test
    fun `an illegal segment is refused as the owner of a photo path`() {
        for (seg in illegal) {
            assertFalse(MediaPaths.isPhotoRelPathForProperty("photos/$seg/insp-1/photo-1.jpg", seg), "owner [$seg]")
        }
    }

    @Test
    fun `a legal segment derives a report path in both slots that the report recogniser accepts`() {
        for (seg in legal) for ((p, i) in reportSlots(seg)) {
            val path = report(p, i)
            assertTrue(PdfArtifactPaths.isReportRelPathShape(path), "report refused [$seg] in $path")
        }
    }

    @Test
    fun `an illegal segment is refused by report derivation and recognition in both slots`() {
        for (seg in illegal) for ((p, i) in reportSlots(seg)) {
            assertFailsWith<IllegalArgumentException>("derived [$seg]") { report(p, i) }
            val path = "reports/$p/$i-landlord-medium.pdf"
            assertFalse(PdfArtifactPaths.isReportRelPathShape(path), "report accepted [$seg] in $path")
        }
    }

    @Test
    fun `each namespace keeps its own pattern and a photo path keeps its owner property`() {
        val photo = MediaPaths.photoRelPath("prop-p", "insp-1", "photo-1")
        val report = report("prop-p", "insp-1")
        assertFalse(PdfArtifactPaths.isReportRelPathShape(photo), "a photo path passed as a report path")
        assertFalse(MediaPaths.isPhotoRelPathShape(report), "a report path passed as a photo path")
        assertFalse(MediaPaths.isPhotoRelPathForProperty(report, "prop-p"), "a report path owned as a photo")
        assertTrue(MediaPaths.isPhotoRelPathForProperty(photo, "prop-p"))
        assertFalse(MediaPaths.isPhotoRelPathForProperty(photo, "prop-q"), "property q owns a photo of p")
    }
}
