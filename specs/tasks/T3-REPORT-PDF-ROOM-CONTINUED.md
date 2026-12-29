---
id: T3-REPORT-PDF-ROOM-CONTINUED
title: A PDF page that continues a room starts with the name of the room and "(continued)"
status: merged
depends_on: [T3-REPORT-PDF-HEADINGS]
parallelizable_with: [T3-REPORT-PAGE-STATE, T1-VERIFIED-REPORT-STAGING]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerPaginationTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - specs/tasks/T3-REPORT-PDF-ROOM-CONTINUED.md
plan_ref: plans/report-look.md
sweep: "git grep -n 'RoomTitleBlock' on 0cdf6d729, android: in the product only ReportComposer makes or names the block, and DocumentPlan declares it. PdfRenderProgramBuilder prints the text of each block without a look at its type. ReportHtmlRenderer and the fingerprint read ReportContent, not the plan. Three test classes read the block."
requirements:
  - R1. WHEN a room continues on a new page, the PDF shall start that page with the name of the room and "(continued)", in one bold line of 16 points, directly above the next part of the room.
  - R2. IF the name and "(continued)" need more than one line, THEN the PDF shall cut the name and print "…" before "(continued)".
  - R3. The PDF shall print the name without "(continued)" where the room starts, and shall print no name of a room above a page that holds no part of that room.
  - R4. The PDF shall print each line of a note and each photo of a room once, inside the body of a page.
forbid:
  - A change to the content, to a fingerprint, to the HTML or to a page margin
  - A new font file or a dependency
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The heading of another section again on its next page, such as Summary or Closing"
  - "A mark on an item that continues on the next page. Its name is already there again"
  - "A new look for a PDF that exists already"
acceptance:
  - "A1 [R1][R3] ReportComposerPaginationTest, a page that continues a room starts with the name of the room above its next part. The first part on a new page is a last item alone, a room photo, or an item after the room photos. A first item goes over three pages. A later item with a note of 0 to 130 lines crosses each limit of a page. The next room keeps its plain name and its gap of 8 mm. No page after the rooms has a name of a room (dod)."
  - "A2 [R1][R2] ReportComposerPaginationTest, the name on a page that continues a room has one line - a name of 48 Chinese letters prints whole. A name of 49 or of 2,760 letters is cut. Each one is in the bold role (dod)."
  - "A3 [R4] The tests of ReportComposerPaginationTest for a long note, for six photos and for a large collection pass. One value changes there: a middle part of a long item is 242 mm high, not 254 mm, because the name takes 12 mm. ReportComposerGoldenTest takes the first name of a room, because a room can have more than one (dod)."
  - "A4 ReportHtmlStreamTest and ReportContentProjectorTest pass unchanged, so the HTML and the fingerprints are as before (dod)."
  - "A5 Attempt evidence holds the section Device check of this card (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests alone. Three tests of ReportComposerPaginationTest fail on their assertions: the two new ones and the one for a large collection."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.*" :core:e2eTest :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.*" :app:assembleDebug
dod_exit: 0
dod_assert: no test of the report packages and of the PDF export fails, and the debug app is built. Without the change of the main file the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - no name on the new page (A1); no name above a room photo, an item after the room photos, a later part of the first item or a later item (A1, one mutant each); the name without "(continued)" (A1); "(continued)" where the room starts (A1); a later item split for the whole page (A1); a later part of the first item split for the whole page (A3); the name on top of the next part (A1); a long name in full (A2); each name cut (A2); a cut name without "…" (A2); the name in regular letters, whole and cut (A2, one mutant each)
doc_sync: None after merge.
---

# T3-REPORT-PDF-ROOM-CONTINUED

## Deliverable
A page that continues a room starts with a line such as **Lounge (continued)**.
Today such a page starts with an item, and only an earlier page says to which room the item belongs.

## Why
In the PDF of the device check of T3-REPORT-PDF-HEADINGS, 6 of the 10 pages with rooms start with an item. They do not name its room at the top. A reader who holds one printed page cannot tell the room.
The card merges before T3-REPORT-PAGE, because a stored PDF keeps its look. The fingerprint stays the same, so the app gives an existing PDF again and does not make it new.

## Decisions
- The repeated name is a second `RoomTitleBlock` with the same id and the same label. Only its printed text differs, so the render program and the writer need no change.
- The repeated name has one line. It takes 12 mm, and 245 mm stay for the room. A photo of a room needs at most 58 mm, so each photo fits below it. The full name stands where the room starts.
- The composer passes the name with each block of the room. It keeps no running room, so nothing has to be cleared before the next room, the appendix or the closing.
- "(continued)" is a fixed English text. The name keeps its own letters, in the bold platform font that prints each room name today.
- An item is split when it is higher than 245 mm, before 257 mm. An item name is refused above 243 mm, before 255 mm. The longest name in the templates has 183 letters, about 3 lines.

## Number of pages
A report can get longer, because each name takes 12 mm. The values after the change come from the composer with the line counts of the two PDFs. No device has measured them.

| Report | Before | After |
|---|---|---|
| PDF of the probe, 8 rooms, 92 items | 17 | 18 |
| the same with more photos and long notes | 21 | 21 |
| test fixture, one item with a note of 22,000 letters and six photos | 20 | 21 |
| test fixture, 20 items, the first with a note of 20,000 letters | 22 | 23 |

Each other report that the six test classes of `:core` lay out keeps its number of pages.

## Device check
As section Device check of T3-REPORT-PDF-PHOTO-LEFT, with the probe `ReportExportProbeActivity` on the candidate. In the PDF:
1. Each page from the first room to the last one starts with the name of a room. "(continued)" stands there when the room started on an earlier page. The expected count is 10 such names on 18 pages.
2. Each repeated name has an item or a photo directly below it, and no item stands on the footer.
3. The pages of the cover, the glossary, the appendix and the closing hold no "(continued)".

Look at the first page with "Lounge (continued)" and at one page with a second room below it. IF the counts differ, THEN record both and look at each page with a room.

## Order
It changes `ReportComposer.kt`, so it runs beside no other card that changes this file.

## Drafting evidence
2026-12-29, prototype on 0cdf6d729:
- The `dod_command` exits 0: 454 tests of the report packages, 6 of `:core:e2eTest` and 78 of the PDF export, 0 failed. One of the 78 was skipped, because it needs photos that are not in the repository.
- Without Gradle, on the code of today: the three tests of A6 fail on their assertions, and the other 47 tests of the two changed classes pass.
- Without Gradle, on the prototype: each of the 15 mutants compiles and fails its test.
- No device check ran.

## Size estimate
A prototype changes 99 lines by `git diff --numstat`.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, no test of the report packages and of the PDF export fails, and the debug app is built.
