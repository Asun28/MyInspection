package nz.myinspection.app.export.pdf

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PdfTextLineBreakTest {
    /** A column six characters wide. */
    private fun six(text: String) = pdfTextLineBreak(text) { minOf(it.length, 6) }

    @Test
    fun `a line ends at the column width and not before`() {
        assertEquals(listOf("xxxxxx"), six("xxxxxx"))
        assertEquals(listOf("xxxxxx", "x"), six("xxxxxxx"))
    }

    @Test
    fun `a line ends at the last space that fits and that space is dropped`() {
        assertEquals(listOf("aaaa", "bbbb"), six("aaaa bbbb"))
        assertEquals(listOf("aa bb", "cc dd"), six("aa bb cc dd"))
        assertEquals(listOf("aaaaaa", "bb"), six("aaaaaa bb"))
        // The dropped space ends the paragraph, so no line follows it.
        assertEquals(listOf("aaaaaa"), six("aaaaaa "))
    }

    @Test
    fun `a remainder without a space that fits breaks after the last character that fits`() {
        assertEquals(listOf("abcdef", "gh"), six("abcdefgh"))
        assertEquals(listOf("一二三四五六", "七"), six("一二三四五六七"))
        assertEquals(listOf("abcdef", "g hij"), six("abcdefg hij"))
        // A space at index 0 is not a break, so no line is empty.
        assertEquals(listOf(" abcde", "fg"), six(" abcdefg"))
    }

    @Test
    fun `a hard line break starts a new line and each paragraph breaks on its own`() {
        assertEquals(listOf("ab", "cd", "ef", "gh"), six("ab\ncd\r\nef\rgh"))
        assertEquals(listOf("aaaa", "bbbb", "cc"), six("aaaa bbbb\ncc"))
    }

    @Test
    fun `an empty paragraph becomes one line holding a single space`() {
        assertEquals(listOf("a", " ", "b"), six("a\n\nb"))
        assertEquals(listOf("a", " "), six("a\n"))
    }

    @Test
    fun `a tab counts as one space`() {
        assertEquals(listOf("a b"), six("a\tb"))
        assertEquals(listOf("aaaa", "bbbb"), six("aaaa\tbbbb"))
    }

    @Test
    fun `a break never splits a surrogate pair`() {
        assertEquals(listOf("abcde", "😀f"), six("abcde😀f"))
        // A high surrogate with no low half after it is not a pair, so the line ends after it.
        assertEquals(listOf("abcde\uD83D", "f"), six("abcde\uD83Df"))
        assertFailsWith<IllegalArgumentException> { pdfTextLineBreak("😀") { 1 } }
    }

    @Test
    fun `each remainder of a paragraph is offered whole, without a line break or a tab`() {
        val offered = mutableListOf<String>()
        pdfTextLineBreak("aaaa bbbb cc\tx\nd") { offered += it; minOf(it.length, 6) }
        assertEquals(listOf("aaaa bbbb cc x", "bbbb cc x", "cc x", "d"), offered)
    }

    @Test
    fun `empty text and a fit count outside the remainder are refused`() {
        assertFailsWith<IllegalArgumentException> { six("") }
        assertFailsWith<IllegalArgumentException> { pdfTextLineBreak("a") { 2 } }
        assertFailsWith<IllegalArgumentException> { pdfTextLineBreak("a") { 0 } }
    }
}
