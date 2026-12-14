package nz.myinspection.app.export.pdf

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PdfTextLineBoxTest {
    private fun box(top: Double, bottom: Double) = PdfGlyphBounds(top, bottom)

    @Test
    fun `two lines that each fit are refused when their union does not`() {
        assertEquals(PdfTextLineBox(-12.0, 1.0, 12.5), pdfTextLineBox(listOf("A"), listOf(box(-12.0, 1.0)), 14))
        assertEquals(PdfTextLineBox(-2.0, 3.0, 6.5), pdfTextLineBox(listOf("g"), listOf(box(-2.0, 3.0)), 14))
        assertFailsWith<IllegalArgumentException> {
            pdfTextLineBox(listOf("A", "g"), listOf(box(-12.0, 1.0), box(-2.0, 3.0)), 14)
        }
    }

    @Test
    fun `later lines extend the top and the bottom of the one range`() {
        val bounds = listOf(box(-8.0, 1.0), box(-10.0, 2.0), box(-9.0, 3.0))
        assertEquals(PdfTextLineBox(-10.0, 3.0, 12.0), pdfTextLineBox(listOf("a", "b", "c"), bounds, 17))
    }

    @Test
    fun `a range equal to the line box fits and one point more is refused`() {
        assertEquals(PdfTextLineBox(-11.0, 3.0, 11.0), pdfTextLineBox(listOf("Ag"), listOf(box(-11.0, 3.0)), 14))
        assertFailsWith<IllegalArgumentException> { pdfTextLineBox(listOf("Ag"), listOf(box(-11.0, 4.0)), 14) }
    }

    @Test
    fun `the range always includes the baseline`() {
        assertEquals(PdfTextLineBox(-9.0, 0.0, 11.5), pdfTextLineBox(listOf("''"), listOf(box(-9.0, -6.0)), 14))
        assertEquals(PdfTextLineBox(0.0, 4.0, 5.0), pdfTextLineBox(listOf("x"), listOf(box(2.0, 4.0)), 14))
    }

    @Test
    fun `non-finite or inverted bounds are refused`() {
        val nan = Double.NaN
        val inf = Double.POSITIVE_INFINITY
        listOf(box(nan, 1.0), box(-1.0, nan), box(-inf, 1.0), box(-1.0, inf), box(3.0, -3.0)).forEach {
            assertFailsWith<IllegalArgumentException>("$it") { pdfTextLineBox(listOf("a"), listOf(it), 14) }
        }
    }

    @Test
    fun `only a blank line may report no ink`() {
        assertEquals(
            PdfTextLineBox(-9.0, 0.0, 11.5),
            pdfTextLineBox(listOf("Kitchen", " "), listOf(box(-9.0, 0.0), null), 14),
        )
        assertFailsWith<IllegalArgumentException> { pdfTextLineBox(listOf("x"), listOf(null), 14) }
        assertFailsWith<IllegalArgumentException> { pdfTextLineBox(listOf("\u200B"), listOf(null), 14) }
    }

    @Test
    fun `an all-blank request centres the baseline in the line box`() {
        assertEquals(PdfTextLineBox(0.0, 0.0, 7.0), pdfTextLineBox(listOf(" ", "  "), listOf(null, null), 14))
    }

    @Test
    fun `bounds are required for every final line`() {
        assertFailsWith<IllegalArgumentException> { pdfTextLineBox(listOf("a", "b"), listOf(box(-5.0, 1.0)), 14) }
        assertFailsWith<IllegalArgumentException> { pdfTextLineBox(emptyList(), emptyList(), 14) }
    }
}
