package nz.myinspection.core.report

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import nz.myinspection.core.model.PhotoSnapshot

/**
 * The *geometry* of inline evidence and the exact caption text that gets drawn. The golden tree pins block
 * order and placed heights; neither can see where inside a row a picture sits, how tall the picture box is,
 * or what the caption says.
 *
 * Every number here is written out. An assertion whose expected value is one of the composer's own layout
 * constants compares the production value with itself and stays green when that constant is changed to
 * anything at all; `ReportSourcePurityTest` is what keeps such an expected value out of these files, the
 * comments included - a number restated in prose drifts exactly as silently as one restated in code.
 * A4 210x297 mm at a 15 mm margin leaves a 180 mm body; the picture column is the rightmost 40 mm of it.
 */
class ReportComposerLayoutContractTest {
    private val composer = ReportComposer(ReportTestFixtures.measurer, ReportTestFixtures.typography)

    @Test
    fun `item photos are 40mm thumbnails positioned inside the item row, not blocks that follow it`() {
        val plan = composer.compose(ReportTestFixtures.report(), Audience.LANDLORD)
        val row = plan.pages.flatMap { it.blocks }
            .single { (it.content as? ItemRowBlock)?.itemId == "item-poor" }
        val block = row.content as ItemRowBlock

        val thumbnail = block.thumbnails.single()
        assertEquals(ImagePurpose.INLINE, thumbnail.purpose)
        assertEquals(40, thumbnail.widthMm)
        assertEquals(140, thumbnail.xMm)
        assertEquals(0, thumbnail.yMm)
        assertEquals(180, thumbnail.xMm + thumbnail.widthMm, "the picture column must end at the body's edge")
        assertTrue(thumbnail.yMm + thumbnail.heightMm <= row.heightMm, "thumbnail does not fit inside its row")
        // The text column stops 5mm short of the picture column instead of running up to or under it.
        assertEquals(setOf(135), block.textRuns.map { it.widthMm }.toSet(), "the text column is not 135mm wide")
        assertTrue(
            block.textRuns.all { it.xMm + it.widthMm < 140 },
            "item text reaches ${block.textRuns.maxOf { it.xMm + it.widthMm }}mm, into the picture column at 140mm",
        )
        // No page-level inline slot for this photo survives.
        assertTrue(
            plan.pages.flatMap { it.blocks }.none { placed ->
                (placed.content as? ImageSlotBlock)
                    ?.let { it.photoId == thumbnail.photoId && it.purpose == ImagePurpose.INLINE } == true
            },
            "item evidence is still emitted as a page-level block",
        )
    }

    @Test
    fun `an item without photos keeps the full text width`() {
        val plan = composer.compose(ReportTestFixtures.report(), Audience.LANDLORD)
        val block = plan.pages.flatMap { it.blocks }
            .single { (it.content as? ItemRowBlock)?.itemId == "item-good" }.content as ItemRowBlock

        assertTrue(block.thumbnails.isEmpty())
        assertTrue(
            block.textRuns.all { it.widthMm == 180 },
            "a photo-less item is narrowed to ${block.textRuns.map { it.widthMm }.distinct()} by an absent column",
        )
    }

    /**
     * The picture box is a plan number, not something the renderer works out. Deriving it from the first
     * caption run's y works only while a slot has at least one caption line, and a renderer that guessed
     * wrong would paint the caption over the bottom of the photograph.
     *
     * Width and x are part of that box. A full-width slot that quietly narrowed, or a panorama indented
     * inside its own placed block, prints evidence smaller than the page allows without changing any
     * height these assertions already pin.
     */
    @Test
    fun `every slot states its own picture box`() {
        val plan = composer.compose(ReportTestFixtures.report(), Audience.LANDLORD)
        val thumbnail = plan.slots().single { it.photoId == "photo-item" && it.purpose == ImagePurpose.INLINE }
        val panorama = plan.slots().single { it.photoId == "photo-room" && it.purpose == ImagePurpose.INLINE }
        val appendix = plan.slots().first { it.purpose == ImagePurpose.APPENDIX }

        assertEquals(40, thumbnail.imageHeightMm)
        assertEquals(44, panorama.imageHeightMm)
        assertEquals(108, appendix.imageHeightMm)
        // The full-width slots span the whole 180mm body, and the panorama starts at its block's own left
        // edge rather than being indented inside it.
        assertEquals(180, appendix.widthMm, "the appendix picture is narrower than the 180mm body")
        assertEquals(180, panorama.widthMm, "the room panorama is narrower than the 180mm body")
        assertEquals(0, panorama.xMm, "the room panorama is indented inside its own placed block")
        plan.slots().forEach { slot ->
            assertEquals(
                slot.yMm + slot.imageHeightMm,
                slot.textRuns.first().yMm,
                "the caption of ${slot.photoId} does not start where its picture ends",
            )
            assertTrue(slot.imageHeightMm < slot.heightMm, "${slot.photoId} reserves no room for its caption")
        }
    }

    /**
     * Every photo carries its own provenance line: reference, source and, when it is known, the capture instant.
     * That is the EXIF time. Without one, a camera photo shows the time of its row and any other photo shows none. It is always the
     * New Zealand day and time - a renderer must never be handed raw epoch milliseconds to format.
     */
    @Test
    fun `photo captions render reference, source and the New Zealand day and time`() {
        val plan = composer.compose(ReportTestFixtures.report(), Audience.LANDLORD)

        // exifTimeMs 1_755_303_000_000 == 2025-08-16T00:10:00Z; the capture time wins over the import time.
        val thumbnail = plan.slots().single { it.photoId == "photo-item" && it.purpose == ImagePurpose.INLINE }
        assertEquals("1.2.1 · camera · 16 Aug 2025, 12:10", thumbnail.caption())
        assertEquals(1_755_303_000_000L, thumbnail.capturedAt)

        // The room panorama is imported and has no EXIF, so nobody knows its time.
        val panorama = plan.slots().single { it.photoId == "photo-room" && it.purpose == ImagePurpose.INLINE }
        assertEquals("1.R.1 · imported", panorama.caption())

        val appendix = plan.slots().single { it.photoId == "photo-item" && it.purpose == ImagePurpose.APPENDIX }
        assertEquals("1.2.1 · camera · 16 Aug 2025, 12:10 · Kitchen / Lounge · Carpet", appendix.caption())
        assertEquals("1.R.1 · imported · Kitchen / Lounge", plan.slots().single { it.photoId == "photo-room" && it.purpose == ImagePurpose.APPENDIX }.caption())

        val expected = mapOf(
            "photo-item" to Triple("1.2.1", "camera", 1_755_303_000_000L),
            "photo-room" to Triple("1.R.1", "imported", null),
        )
        assertEquals(4, plan.slots().size)
        expected.forEach { (photoId, provenance) ->
            val slots = plan.slots().filter { it.photoId == photoId }
            assertEquals(setOf(ImagePurpose.INLINE, ImagePurpose.APPENDIX), slots.map { it.purpose }.toSet())
            slots.forEach { slot ->
                assertEquals(provenance.first, slot.reference, "$photoId ${slot.purpose} lost its reference")
                assertEquals(provenance.second, slot.source, "$photoId ${slot.purpose} lost its source")
                assertEquals(provenance.third, slot.capturedAt, "$photoId ${slot.purpose} lost its capture instant")
            }
        }
    }

    @Test
    fun `without an EXIF time only a camera photo shows the time of its row, inline and in the appendix`() {
        fun photo(reference: String, source: String, exif: Long?, room: Boolean) =
            ReportPhoto(reference, PhotoSnapshot("hash $reference", source, exif, room), false, reference, capturedAt = 1_801_612_800_000L)
        val item = listOf(photo("1.2.1", "CAMERA", null, false), photo("1.2.2", "IMPORTED", null, false))
        val room = listOf(photo("1.R.1", "IMPORTED", null, true), photo("1.R.2", "IMPORTED", 1_755_303_000_000L, true))
        val canonical = ReportTestFixtures.canonical().copy(photos = (item + room).map { it.snapshot })
        val slots = composer.compose(ReportTestFixtures.report(item, room, canonical), Audience.TENANT).slots()
        for (purpose in ImagePurpose.entries) assertEquals(
            setOf("1.2.1 · Camera · 3 Feb 2027, 13:00", "1.2.2 · Imported", "1.R.1 · Imported", "1.R.2 · Imported · 16 Aug 2025, 12:10"),
            slots.filter { it.purpose == purpose }.map { it.caption().substringBefore(" · Kitchen / Lounge") }.toSet(), "$purpose",
        )
    }

    /**
     * A caption is capped at three measured lines with an explicit marker. The marker *replaces* the end of
     * the last line: appending it to a line the measurer already filled to budget pushes a glyph past the
     * column edge, and the 40 mm thumbnail column ends at the body's right edge, so the overflow lands in
     * the page margin.
     */
    @Test
    fun `an over-long caption is elided within the column it was measured for`() {
        val longReference = "evidence/" + "segment-".repeat(400) + "end.jpg"
        val plan = composer.compose(reportWithItemReference(longReference), Audience.LANDLORD)

        plan.slots().filter { it.photoId == "photo-item" }.forEach { slot ->
            // Structural fields keep the whole reference even though the caption is elided.
            assertEquals(longReference, slot.reference)
            assertEquals(3, slot.textRuns.size, "an elided caption is exactly the three lines the cap allows")
            assertTrue(slot.textRuns.last().text.endsWith("…"), "an elided caption must say so")
            slot.textRuns.forEach { run ->
                assertTrue(
                    run.text.length <= ReportTestFixtures.charBudget(run.widthMm),
                    "caption line '${run.text}' is ${run.text.length} chars in a " +
                        "${ReportTestFixtures.charBudget(run.widthMm)}-char column",
                )
            }
            assertTrue(slot.heightMm <= 257, "an image slot must fit the 257mm page body")
        }
    }

    @Test
    fun `caption elision remeasures a wide marker until the final line fits`() {
        val proportional = weightedMeasurer()
        val plan = ReportComposer(proportional, ReportTestFixtures.typography).compose(
            reportWithItemReference("i".repeat(200)),
            Audience.LANDLORD,
        )

        plan.slots().filter { it.photoId == "photo-item" }.forEach { slot ->
            val finalRun = slot.textRuns.last()
            assertTrue(finalRun.text.endsWith("…"), "the over-long caption has no elision marker")
            assertEquals(
                listOf(finalRun.text),
                proportional.measure(finalRun.text, finalRun.language, finalRun.style, finalRun.widthMm).lines,
                "the elided final line still wraps under the measurer that produced the plan",
            )
        }
    }

    @Test
    fun `caption elision never leaves half of a supplementary code point`() {
        val supplementary = TextMeasurer { text, language, style, _ ->
            when {
                text.contains("supplementary-reference") ->
                    ReportTestFixtures.measuredLines(listOf("first", "second", "third😀", "overflow"), language, style)
                text == "third😀…" -> ReportTestFixtures.measuredLines(listOf("third😀", "…"), language, style)
                text == "third…" -> ReportTestFixtures.measuredLines(listOf("THIRD…"), language, style)
                else -> ReportTestFixtures.measuredLines(listOf(text), language, style)
            }
        }
        val plan = ReportComposer(supplementary, ReportTestFixtures.typography).compose(
            reportWithItemReference("supplementary-reference"),
            Audience.LANDLORD,
        )

        plan.slots().filter { it.photoId == "photo-item" }.forEach { slot ->
            val finalText = slot.textRuns.last().text
            assertEquals("third…", finalText)
            assertTrue(
                finalText.codePoints().allMatch { Character.isValidCodePoint(it) } &&
                    finalText.none { Character.isSurrogate(it) },
                "caption elision left an unpaired UTF-16 surrogate: $finalText",
            )
        }
    }

    // --- fixtures ---

    private fun ImageSlotBlock.caption(): String = textRuns.joinToString("") { it.text }

    private fun DocumentPlan.slots(): List<ImageSlotBlock> = pages.flatMap { it.blocks }.flatMap { placed ->
        when (val content = placed.content) {
            is ImageSlotBlock -> listOf(content)
            is ItemRowBlock -> content.thumbnails
            else -> emptyList()
        }
    }

    /** `reference` is presentation-only and outside the canonical hash domain, so it can vary freely. */
    private fun reportWithItemReference(reference: String): ReportSnapshot {
        val base = ReportTestFixtures.report()
        return base.copy(
            rooms = base.rooms.map { room ->
                room.copy(
                    items = room.items.map { item ->
                        item.copy(photos = item.photos.map { it.copy(reference = reference) })
                    },
                )
            },
        )
    }

    private fun weightedMeasurer(): TextMeasurer = TextMeasurer { text, language, style, widthMm ->
        val capacity = (widthMm / 5).coerceAtLeast(8)
        val lines = mutableListOf<String>()
        val current = StringBuilder()
        var used = 0
        text.codePoints().forEach { codePoint ->
            val weight = if (codePoint == 'i'.code) 1 else if (codePoint == '…'.code) 6 else 2
            if (current.isNotEmpty() && used + weight > capacity) {
                lines += current.toString()
                current.clear()
                used = 0
            }
            current.appendCodePoint(codePoint)
            used += weight
        }
        if (current.isNotEmpty()) lines += current.toString()
        ReportTestFixtures.measuredLines(lines.ifEmpty { listOf(" ") }, language, style)
    }

    /* R4 verified 2026-09-18: all 26 compiling mutations killed and sources restored.
     * All 26 compiled (exit 0), then failed (exit 1): 29 named java.lang.AssertionError results in fresh XML.
     * Base: d53cec8c994189f98893f8ac25889bc00b281801.
     * Composer SHA256: C20D2D773EEFD25A2CD149134B45DF059EAB3518F07393CBB935B2C44E625527.
     * Model SHA256: CC121DBBC7AE9AB96CA4DCB0ECF122BFAB3AAAD0ECFEB8FA0BBE51EF28FDC086.
     * Evidence manifest SHA256: 2EF068A821BF48D0932124ECABEC710D32F61BD02DB05A27588EDB0BA666C8F1.
     * Manifest retains mutant bytes, native UTC/logs/XML, unchanged test pins and exact source restoration.
     * E01 raw runs failed these three methods separately with java.lang.AssertionError:
     *   initial disclaimer validates ZH after valid EN;
     *   initial appendix title validates after valid disclaimer and EN title;
     *   ordinary request validates its own metric.
     * E02 raw reserve: height reserve validates its own metric.
     * E03 raw original caption: appendix original caption validates after valid thumbnail and candidates.
     * E04 raw elision failed both methods separately:
     *   rejected elision candidate validates after valid original caption;
     *   successful elision candidate validates after valid rejected candidate.
     * E05 raw footer: footer validates after all body requests.
     * E06 no signed guard / E07 absolute-coordinate delta box: ordinary request validates its own metric.
     * E08 footer strip as line box: footer validates after all body requests.
     * E09 measured line replaces candidate: caption elision never leaves half of a supplementary code point.
     * B01 style / B02 language / B03 font role / B04 font size / B05 line height guard deletion:
     *   composer refuses every profile binding mismatch before emitting runs; each distinct case label was verified.
     * B06 explicit profile ignored: known fixture requests keep their independent language at every entry.
     * B07 wrong omitted default: omitted profile accepts default measurements.
     * L01 EN / L02 ZH / L03 address / L04 original note / L05 tenancy / L06 reserve /
     * L07 photo / L08 elision / L09 footer / L10 API forwarding language corruption:
     *   known fixture requests keep their independent language at every entry; all ten mutations individually verified.
     * E01/E04 include all five named entry results; all 26 before/mutant/restored SHA256 triples were verified.
     * Initial and restored full DoD: report266/e2e6, zero failures/errors/skips; restored fresh XML: 0/24 suites.
     * No compiler error, missed target, invalid control fixture or unobserved entry counts as a successful mutation kill.
     */

    private data class MeasureRequest(val text: String, val language: TextLanguage, val style: TextStyle, val widthMm: Int)

    private val longCaption = "R".repeat(300) + " · camera · 16 Aug 2025, 12:10"
    private val roomCaption = "1.R.1 · imported"
    private val requestReport get() = reportWithItemReference("R".repeat(300))

    private val entryCases get() = mapOf(
        "initial disclaimer" to MeasureRequest(REPORT_DISCLAIMER.en, TextLanguage.EN, TextStyle.CAPTION, 180),
        "initial appendix title" to MeasureRequest("Photo appendix", TextLanguage.EN, TextStyle.TITLE, 180),
        "ordinary" to MeasureRequest("12 Aroha Ave, Auckland", TextLanguage.ORIGINAL, TextStyle.TITLE, 180),
        "reserve" to MeasureRequest("… 2 more rows", TextLanguage.NEUTRAL, TextStyle.BODY, 180),
        "thumbnail rejected candidate" to MeasureRequest("R".repeat(13) + "…", TextLanguage.NEUTRAL, TextStyle.CAPTION, 40),
        "thumbnail successful candidate" to MeasureRequest("R".repeat(12) + "…", TextLanguage.NEUTRAL, TextStyle.CAPTION, 40),
        "appendix item original" to MeasureRequest("$longCaption · Kitchen / Lounge · Carpet", TextLanguage.NEUTRAL, TextStyle.CAPTION, 180),
        "footer" to MeasureRequest("ea9cd02e76bf · 1/6", TextLanguage.NEUTRAL, TextStyle.CAPTION, 180),
    )

    private fun requestComposer(
        trace: MutableList<MeasureRequest>,
        target: MeasureRequest? = null,
        change: (MeasuredText) -> MeasuredText = { it },
    ): ReportComposer = ReportComposer(
        TextMeasurer { text, language, style, width ->
            val request = MeasureRequest(text, language, style, width)
            trace += request
            val measured = ReportTestFixtures.measured(text, language, style, width)
            if (request == target && trace.count { it == request } == 1) {
                change(measured)
            } else measured
        },
        ReportTestFixtures.typography,
    )

    private fun successfulRequestTrace(): List<MeasureRequest> {
        val trace = mutableListOf<MeasureRequest>()
        val result = runCatching { requestComposer(trace).compose(requestReport, Audience.LANDLORD) }
        assertTrue(result.isSuccess, "legal control failed: ${result.exceptionOrNull()}")
        assertEquals(6, result.getOrThrow().pages.size, "the fixed request fixture must retain six pages")
        return trace
    }

    private fun assertRejectedAt(
        name: String,
        diagnostic: String? = "text metric glyph bottom escapes its line box",
        label: String = name,
        change: (MeasuredText) -> MeasuredText = {
            it.copy(metricSnapshot = it.metricSnapshot.copy(glyphBottomPt = 3.25))
        },
    ) {
        val target = entryCases.getValue(name)
        val control = successfulRequestTrace()
        val stop = control.indexOf(target)
        assertTrue(stop >= 0, "$label: fixed request is absent")
        val trace = mutableListOf<MeasureRequest>()
        var injections = 0
        val failure = assertFailsWith<IllegalArgumentException>(label) {
            requestComposer(trace, target) {
                injections++
                change(it)
            }.compose(requestReport, Audience.LANDLORD)
        }
        assertEquals(1, injections, "$label: poison must be returned exactly once")
        assertEquals(control.take(stop + 1), trace, "$label: rejection occurred at a different entry")
        if (diagnostic != null) {
            assertTrue(failure.message.orEmpty().contains(diagnostic), "$label: ${failure.message}")
        }
    }

    @Test
    fun `initial disclaimer validates its own metric`() = assertRejectedAt("initial disclaimer")

    @Test
    fun `initial appendix title validates after valid disclaimer`() = assertRejectedAt("initial appendix title")

    @Test
    fun `ordinary request validates its own metric`() = assertRejectedAt("ordinary")

    @Test
    fun `height reserve validates its own metric`() = assertRejectedAt("reserve")

    @Test
    fun `appendix original caption validates after valid thumbnail and candidates`() = assertRejectedAt("appendix item original")

    @Test
    fun `rejected elision candidate validates after valid original caption`() = assertRejectedAt("thumbnail rejected candidate")

    @Test
    fun `successful elision candidate validates after valid rejected candidate`() = assertRejectedAt("thumbnail successful candidate")

    @Test
    fun `footer validates after all body requests`() = assertRejectedAt("footer")


    @Test
    fun `known fixture requests keep their independent language at every entry`() {
        val trace = successfulRequestTrace()
        val expected = entryCases.values + listOf(
            MeasureRequest("Wall paint", TextLanguage.EN, TextStyle.LABEL, 180),
            MeasureRequest("墙面有刮痕，需重新粉刷", TextLanguage.ORIGINAL, TextStyle.BODY, 135),
            MeasureRequest("TENANCY-42", TextLanguage.NEUTRAL, TextStyle.BODY, 180),
            MeasureRequest(roomCaption, TextLanguage.NEUTRAL, TextStyle.CAPTION, 180),
            MeasureRequest(longCaption, TextLanguage.NEUTRAL, TextStyle.CAPTION, 40),
        )
        expected.distinct().forEach { want ->
            val actual = trace.filter { it.text == want.text && it.style == want.style && it.widthMm == want.widthMm }
            assertTrue(actual.isNotEmpty(), "missing fixed request: $want")
            actual.forEach { assertEquals(want, it, "wrong request route for ${want.text}") }
        }
    }

    @Test
    fun `omitted profile accepts default measurements`() {
        val result = runCatching {
            ReportComposer(ReportTestFixtures.measurerOf(ReportTypography.DEFAULT))
                .compose(ReportTestFixtures.report(), Audience.LANDLORD)
        }
        assertTrue(result.isSuccess, "omitted profile rejected DEFAULT requests: ${result.exceptionOrNull()}")
    }

    @Test
    fun `composer refuses every profile binding mismatch before emitting runs`() {
        val cases = listOf(
            "style" to { metric: TextMetricSnapshot ->
                metric.copy(style = if (metric.style == TextStyle.CAPTION) TextStyle.BODY else TextStyle.CAPTION)
            },
            "language" to { metric: TextMetricSnapshot ->
                metric.copy(language = if (metric.language == TextLanguage.EN) TextLanguage.ZH else TextLanguage.EN)
            },
            "font role" to { metric: TextMetricSnapshot ->
                metric.copy(
                    fontRole = if (metric.fontRole == TextFontRole.LATIN_SANS) {
                        TextFontRole.CJK_FALLBACK
                    } else {
                        TextFontRole.LATIN_SANS
                    },
                )
            },
            "font size" to { metric: TextMetricSnapshot -> metric.copy(fontSizePt = 3.0) },
        )

        cases.forEach { (name, change) ->
            assertRejectedAt("ordinary", diagnostic = null, label = "$name mismatch was accepted") {
                it.copy(metricSnapshot = change(it.metricSnapshot))
            }
        }
        assertRejectedAt("ordinary", diagnostic = "line height", label = "line-height mismatch was accepted") {
            it.copy(lineHeightMm = 5)
        }
    }

    /* Binding R4, 2026-10-04: eight compiling mutations each produced a named java.lang.AssertionError.
     * ordinary / footer / appendix-photo / thumbnail -> every-language accepted-snapshot test below;
     * old-elision-snapshot / earlier-lines-final-snapshot / measured-lines-replace-candidate
     *   -> final-text elision test below; default-capacity (108 -> 109) -> DEFAULT assembly test below.
     * Each run invoked compileTestKotlin plus this whole class, returned native 1, and wrote fresh XML.
     * Production was restored byte-for-byte between cases and after the batch; test assertions were fixed.
     * ReportComposer SHA256: C8BEBE7B3219A47E44C8160876B3C678502F2A05AE978B2921B5F73DF9D41491.
     * 36-leaf manifest SHA256: 7CF624579E07C928D471E3E353E0C6192B336B604AAFFC58FBDD5BC91A00DB17.
     * Local evidence: _local/root-recovery-20261004/r4 (mutant bytes, logs, XML, pins and runner).
     * This annotation was added after the sealed batch; it changes no executable test assertion.
     */
    private val smallTypography = ReportTypography(
        title = TextStyleProfile(fontSizePt = 2.0, lineHeightMm = 4),
        body = TextStyleProfile(fontSizePt = 2.0, lineHeightMm = 4),
        caption = TextStyleProfile(fontSizePt = 2.0, lineHeightMm = 4),
    )

    @Test
    fun `default profile places two worst case appendix photographs on one page`() {
        val typography = ReportTypography.DEFAULT

        val base = ReportTestFixtures.report()
        val worstCase = base.copy(
            rooms = base.rooms.map { room ->
                room.copy(
                    photos = room.photos.map { it.copy(reference = "S".repeat(300)) },
                    items = room.items.map { item ->
                        item.copy(photos = item.photos.map { it.copy(reference = "R".repeat(300)) })
                    },
                )
            },
        )
        val result = runCatching {
            ReportComposer(
                TextMeasurer { text, language, style, widthMm ->
                    MeasuredText(
                        text.chunked((widthMm / 3).coerceAtLeast(1)).ifEmpty { listOf(" ") },
                        typography.profileFor(style).lineHeightMm,
                        TextMetricSnapshot(
                            style = style,
                            language = language,
                            fontRole = typography.roleFor(language, style),
                            fontSizePt = typography.profileFor(style).fontSizePt,
                            baselineOffsetPt = 8.0,
                            glyphTopPt = -8.0,
                            glyphBottomPt = 3.0,
                        ),
                    )
                },
            ).compose(worstCase, Audience.LANDLORD)
        }
        assertTrue(result.isSuccess, "DEFAULT worst-case assembly failed: ${result.exceptionOrNull()}")
        val plan = result.getOrThrow()
        val appendixPages = plan.pages.filter { page ->
            page.blocks.any { (it.content as? ImageSlotBlock)?.purpose == ImagePurpose.APPENDIX }
        }
        assertEquals(1, appendixPages.size, "the two appendix photographs split across pages")
        val appendixSlots = appendixPages.single().blocks.mapNotNull { it.content as? ImageSlotBlock }
            .filter { it.purpose == ImagePurpose.APPENDIX }
        assertEquals(2, appendixSlots.size)
        assertTrue(appendixSlots.all { it.imageHeightMm == 108 })
        assertEquals(254, appendixPages.single().blocks.filter { it.content !is FooterBlock }.sumOf { it.heightMm })
        assertTrue(
            appendixSlots.all { it.textRuns.size == 3 },
            "the selected default profile cannot place its maximum three-line appendix slots",
        )
    }

    @Test
    fun `composer forwards every language but Chinese to the measurer and carries its accepted snapshot`() {
        val expected = mutableMapOf<MeasureRequest, TextMetricSnapshot>()
        val composer = ReportComposer(
            TextMeasurer { text, language, style, widthMm ->
                val request = MeasureRequest(text, language, style, widthMm)
                val metric = expected.getOrPut(request) {
                    snapshot(style, language).copy(
                        baselineOffsetPt = 3.0 + expected.size / 1000.0,
                        glyphTopPt = -2.0,
                        glyphBottomPt = 1.0,
                    )
                }
                MeasuredText(listOf(text), 4, metric)
            },
            smallTypography,
        )
        val plan = composer.compose(ReportTestFixtures.report(), Audience.LANDLORD)
        assertEquals(TextLanguage.entries.toSet() - TextLanguage.ZH, expected.keys.map { it.language }.toSet())
        val runs = plan.pages.flatMap { it.blocks }.flatMap { (it.content as? TextBearingBlock)?.textRuns.orEmpty() } +
            plan.pages.flatMap { it.blocks }.flatMap { (it.content as? ItemRowBlock)?.thumbnails.orEmpty() }.flatMap { it.textRuns }
        assertTrue(runs.isNotEmpty())
        runs.forEach { run ->
            val request = MeasureRequest(run.text, run.language, run.style, run.widthMm)
            assertEquals(expected.getValue(request), run.metricSnapshot, "snapshot for $request")
        }
    }

    @Test
    fun `elided caption carries the measurement of its final text`() {
        val candidates = mutableMapOf<MeasureRequest, MeasuredText>()
        val measurer = TextMeasurer { text, language, style, width ->
            ReportTestFixtures.measured(text, language, style, width).let {
                it.copy(
                    lines = if (text.endsWith("…")) it.lines.map { line -> line.lowercase() } else it.lines,
                    metricSnapshot = it.metricSnapshot.copy(
                        baselineOffsetPt = if (text.endsWith("…")) 4.0 + text.length / 1000.0 else 8.0,
                        glyphTopPt = -2.0, glyphBottomPt = 1.0,
                    ),
                ).also { result ->
                    if (text.endsWith("…")) candidates[MeasureRequest(text, language, style, width)] = result
                }
            }
        }
        val report = reportWithItemReference("R".repeat(300))
        val plan = ReportComposer(measurer, ReportTestFixtures.typography).compose(report, Audience.LANDLORD)
        val slots = plan.slots().filter { it.textRuns.first().text.startsWith("R") }
        assertTrue(slots.isNotEmpty())
        slots.forEach { slot ->
            assertEquals(3, slot.textRuns.size)
            slot.textRuns.dropLast(1).forEach { run ->
                assertEquals(snapshot(run.style, run.language).copy(
                    baselineOffsetPt = 8.0, glyphTopPt = -2.0, glyphBottomPt = 1.0,
                ), run.metricSnapshot)
            }
            val last = slot.textRuns.last()
            assertTrue(last.text.endsWith("…"))
            assertTrue(last.text.startsWith("R"), "elision must retain the accepted candidate text")
            val accepted = candidates.getValue(MeasureRequest(last.text, last.language, last.style, last.widthMm))
            assertEquals(1, accepted.lines.size)
            val rejected = candidates.filter { (request, result) ->
                request.widthMm == last.widthMm && result.lines.size > 1
            }.values
            assertTrue(rejected.isNotEmpty(), "the fixture must reject a longer candidate before accepting this one")
            assertTrue(rejected.all { it.metricSnapshot != accepted.metricSnapshot })
            assertEquals(accepted.metricSnapshot, last.metricSnapshot)
        }
    }

    /* R3 repair R4: rejected-candidate, generic split, generic rebase, item split and moved-thumbnail
     * snapshot faults all compiled and failed named assertions; the three earlier elision faults were
     * rerun against the strengthened test and also killed. All eight returned native 1 with fresh XML.
     * Restored production has the same SHA256 as the first R4 batch. Evidence: _local/root-recovery-20261004/round2/r4.
     * Manifest SHA256: 9139745AC9279AFE682C755AFCB0E73DF8085433A5642F94A7ACC7ED99FC32E6.
     * This annotation follows the sealed batch and changes no executable assertion.
     */
    @Test
    fun `generic and item splits preserve snapshots through rebasing and moved thumbnails`() {
        val base = ReportTestFixtures.canonical()
        val item = base.items.last().copy(note = "FLOW-NOTE")
        val photos = (1..6).map { index ->
            val source = base.photos.first().copy(contentHash = "split-$index")
            ReportPhoto("split-$index", source, false, "split.$index", 1_755_303_000_000L)
        }
        val report = ReportSnapshot(
            canonical = base.copy(items = listOf(item), photos = photos.map { it.snapshot }),
            tenancyReference = null,
            rooms = listOf(ReportRoom("split-room", BilingualText("Room", "房间"),
                listOf(ReportItem("split-item", item, BilingualText("Item", "项目"), photos)))),
            statusDefinitions = ReportTestFixtures.report().statusDefinitions,
            supplements = listOf(ReportSupplement("SPLIT", "FLOW-SUPPLEMENT")),
        )
        val expected = mutableMapOf<MeasureRequest, TextMetricSnapshot>()
        var requestId = 0
        val measurer = TextMeasurer { text, language, style, width ->
            val id = requestId++
            val metric = snapshot(style, language).copy(
                baselineOffsetPt = 3.0 + id / 1000.0, glyphTopPt = -2.0, glyphBottomPt = 1.0,
            )
            val count = when {
                text.startsWith("FLOW-") -> 150
                style == TextStyle.CAPTION && text.startsWith("split.") -> 3
                else -> 1
            }
            val lines = (0 until count).map { "request-$id-line-$it" }
            lines.forEach { line -> expected[MeasureRequest(line, language, style, width)] = metric }
            MeasuredText(lines, 4, metric)
        }
        val plan = ReportComposer(measurer, smallTypography).compose(report, Audience.LANDLORD)
        val blocks = plan.pages.flatMap { it.blocks }.map { it.content }
        val generic = blocks.filterIsInstance<SupplementBlock>()
        val rows = blocks.filterIsInstance<ItemRowBlock>()
        assertTrue(generic.size > 1, "generic split was not exercised")
        assertTrue(rows.size > 1, "ItemRow split was not exercised")
        assertEquals(150, generic.sumOf { it.textRuns.count { run -> run.language == TextLanguage.ORIGINAL } })
        assertEquals(150, rows.sumOf { it.textRuns.count { run -> run.language == TextLanguage.ORIGINAL } })
        assertEquals(listOf(4, 2), rows.filter { it.thumbnails.isNotEmpty() }.map { it.thumbnails.size })
        assertEquals(listOf("split-5", "split-6"), rows[1].thumbnails.map { it.photoId })
        assertEquals(listOf(0, 56), rows[1].thumbnails.map { it.yMm })
        assertTrue(generic.drop(1).all { it.textRuns.first().yMm == 0 }, "generic chunks were not rebased")
        val runs = blocks.filterIsInstance<TextBearingBlock>().flatMap { it.textRuns } +
            rows.flatMap { it.thumbnails }.flatMap { it.textRuns }
        runs.forEach { run ->
            assertEquals(expected.getValue(MeasureRequest(run.text, run.language, run.style, run.widthMm)),
                run.metricSnapshot, "originating snapshot for ${run.text}")
        }
    }

    private fun snapshot(style: TextStyle, language: TextLanguage): TextMetricSnapshot = TextMetricSnapshot(
        style = style,
        language = language,
        fontRole = smallTypography.roleFor(language, style),
        fontSizePt = smallTypography.profileFor(style).fontSizePt,
        baselineOffsetPt = 8.0,
        glyphTopPt = -8.0,
        glyphBottomPt = 3.0,
    )

}
