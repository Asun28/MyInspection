package nz.myinspection.app.export.pdf

/**
 * Breaks [text] into its final lines, first line first. CR LF, CR and LF each end a paragraph, and every paragraph
 * starts a new line; an empty paragraph becomes one line holding a single space, so no line is empty. A tab counts
 * as one space. [fitCount] answers how many leading characters of a remainder fit the column. A line ends at the
 * last space that fits, from index 1, and that space is dropped; else it ends after the last character that fits,
 * but never between the two halves of a surrogate pair. Empty text is refused, and so is a fit count outside 1 to
 * the remainder length or one that leaves no whole character.
 */
internal fun pdfTextLineBreak(text: String, fitCount: (String) -> Int): List<String> {
    require(text.isNotEmpty()) { "text to break must not be empty" }
    return text.lines().flatMap { if (it.isEmpty()) listOf(" ") else breakParagraph(it.replace('\t', ' '), fitCount) }
}

private fun breakParagraph(paragraph: String, fitCount: (String) -> Int): List<String> {
    val lines = mutableListOf<String>()
    var rest = paragraph
    while (true) {
        val fit = fitCount(rest)
        require(fit in 1..rest.length) { "a fit count of $fit is outside 1..${rest.length} for '$rest'" }
        if (fit == rest.length) return lines + rest
        val space = rest.lastIndexOf(' ', fit)
        if (space > 0) {
            lines += rest.substring(0, space)
            rest = rest.substring(space + 1)
            if (rest.isEmpty()) return lines
            continue
        }
        val end = if (Character.isSurrogatePair(rest[fit - 1], rest[fit])) fit - 1 else fit
        require(end > 0) { "no whole character of '$rest' fits the column" }
        lines += rest.substring(0, end)
        rest = rest.substring(end)
    }
}
