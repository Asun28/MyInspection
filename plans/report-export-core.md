---
slug: report-export-core
title: The report export in cards of at most 120 changed lines, from the database to a verified PDF file
spec: docs/adr/0007-report-interchange.md
size: T0
status: draft
created: 2026-12-23T00:00:00Z
---

# Report export core

The export follows [ADR-0007](../docs/adr/0007-report-interchange.md) and the verified artifact boundary in [android-module-boundaries.md](../specs/android-module-boundaries.md).
The owner limit of 2026-12-22 is 120 changed lines for each card. The first text of T3-REPORT-EXPORT-CORE needs several times that, so this plan splits it.

## What exists on 85ad394c

- The projection (`ReportContentAdapter`), the PDF composer, the print program, its executor, the Android text measurer, the Android document and the HTML renderer exist with tests.
- The receipt table `report_export_receipt` and `PdfArtifactPaths` exist.
- No product code reads a `ReportSnapshot` from the database, names the rooms, defines the statuses, joins the PDF steps or writes a report file.
- `MediaArchiveLedger.recordReportExport` can store a PDF receipt. It has no caller and checks no file.

## Cards, in order

| Card | Result | Needs | Prototype lines |
|---|---|---|---|
| T3-REPORT-WORDING | room names and status glossary, in English | T3-REPORT-TEXT-TYPE | 81 |
| T3-REPORT-PHOTOS-READ | the photos of one room from the database | none | 79 |
| T3-REPORT-ROOMS-READ | rooms and items from the database | T3-REPORT-WORDING, T3-REPORT-PHOTOS-READ | 97 |
| T3-REPORT-FINALIZED-READ | the complete report input, checked against the stored data hash | T3-REPORT-ROOMS-READ | 114 |
| T3-REPORT-FILE-VERIFY | the check of a stored report file against its digest | none | 72 |
| T3-REPORT-FILE-PUBLISH | a verified report file, moved into place atomically | T3-REPORT-FILE-VERIFY | 70 |
| T3-REPORT-RECEIPT-PUBLISH | the receipt and the typed VerifiedReportArtifact | T3-REPORT-FILE-PUBLISH | 106 |
| T3-REPORT-RECEIPT-REPEAT | the stored report for an exact repeat, and one report for each audience and quality | T3-REPORT-RECEIPT-PUBLISH | 50 |
| T3-REPORT-PDF-WRITE | PDF bytes from a projected report | none | 98 |
| T3-REPORT-IMPORTED-PHOTO-TIME | an imported photo without an EXIF time shows no time (issue #836) | none; not beside T3-REPORT-PDF-COVER-FACTS | 59 |
| T3-REPORT-PDF-COVER-FACTS | the PDF cover states the finalized time, the audience, the template and the photo scope (issue #837) | none; not beside T3-REPORT-IMPORTED-PHOTO-TIME | 30 |
| T3-REPORT-PHOTO-SCOPE-WORDS | the PDF cover prints `Private photos: left out` or `Private photos: allowed`, and the integrity list of the HTML prints the same label and value, in place of a code name (owner ruling, 2026-12-24) | T3-REPORT-PDF-COVER-FACTS | 19 |
| T3-REPORT-EXPORT-CORE | `exportPdf` joins the reader, the projection, the PDF writer and the publisher, and names what came of it | every card above | 114 |
| T3-REPORT-EXPORT-FAILURES | damaged rows, missing photos and a full disk as results, and no receipt for a file whose write failed | T3-REPORT-EXPORT-CORE | 109 |
| T3-REPORT-EXPORT-WIRING | the Android writer in `AppServices`, and a device check that makes the first PDF from database rows | T3-REPORT-EXPORT-FAILURES, and T3-REPORT-SIGNATURE-LINES of [report-look.md](report-look.md) | 114 |
| T3-REPORT-EXPORT-AFTER-SUPPLEMENT | a report with another content, for example after a supplement, gets its own file and the receipt, and the earlier receipt stays as proof. Frozen path: the owner approved the query and its exact text on 2026-12-25 | T3-REPORT-EXPORT-FAILURES | 84 |
| T3-REPORT-PHOTO-CHANGED | a new report is refused when the file of a camera photo changed, and the answer names the photos (issues #882 and #894) | none | 46 |
| T3-REPORT-PAGE-STATE | the states Generating, Ready and Failed for each audience, with a text for each answer of the export | T3-REPORT-PHOTO-CHANGED | 109 |
| T3-REPORT-PAGE | the page `REPORT_EXPORT` after the finish of an inspection: the user chooses the audience, and one action makes the PDF | T2-CAP2-UI-REVIEW-FINISH, T3-REPORT-PAGE-STATE, and T3-REPORT-PDF-HEADINGS and T3-REPORT-PDF-ROOM-CONTINUED of [report-look.md](report-look.md) | 115 |
| T1-VERIFIED-REPORT-STAGING | a copy of a verified report for another app, under a random name in a folder of its own, for a day | none | 110 |
| T1-REPORT-COPY-PROVIDER | a link to such a copy that another app can read only with a grant, and a readable file name without an address | T1-VERIFIED-REPORT-STAGING | 83 |
| T3-REPORT-SAVE-DOCUMENT | the bytes of a verified report go into the document that the user chose, the app reads them back, and each failure has a text | T1-VERIFIED-REPORT-STAGING | 99 |
| T3-REPORT-HAND-OFF | the intents of Open and Share with a temporary read grant, a new check of the report before each, and a text when no app opens | none | 67 |
| T3-REPORT-HAND-OFF-STATE | the agreement of the user before a hand-off, one hand-off at a time, and no other app over a page that is not in front | T3-REPORT-HAND-OFF | 67 |
| T3-REPORT-MAKING-BACK | after the return from another app only a new process makes the report without a tap, and the agreement counts only for its own report | T3-REPORT-PAGE-STATE, T3-REPORT-HAND-OFF-STATE | 35 |
| T3-REPORT-SAVE-VERIFIED | a save asks core for the report again, and a text says when the app wrote nothing to the file | T3-REPORT-SAVE-DOCUMENT, T3-REPORT-HAND-OFF | 57 |
| T3-REPORT-PAGE-OPEN | Open PDF on the report page, after the sentence that a copy leaves the app | T1-REPORT-COPY-PROVIDER, T3-REPORT-HAND-OFF-STATE, T3-REPORT-MAKING-BACK, T3-REPORT-PAGE | 95 |
| T3-REPORT-SHEET-STATE | the finished inspections of a property for its page, and the reports that the app keeps after the user left them | T3-REPORT-PAGE-STATE, T3-REPORT-HAND-OFF-STATE | 85 |
| T3-REPORT-SHEET | a list of the finished inspections on the page of a property, and a tap opens the sheet `REPORT_ACTION_SHEET` with the reports and Open PDF | T3-REPORT-PAGE-OPEN, T3-REPORT-SHEET-STATE | 97 |
| T3-REPORT-SHEET-SHARE | Share PDF on the sheet | T3-REPORT-SHEET | 43 |

T3-REPORT-WORDING, T3-REPORT-PHOTOS-READ, T3-REPORT-FILE-VERIFY and T3-REPORT-PDF-WRITE share no file and can run at the same time.
A report prints English only since the owner ruling of 2026-12-24. [report-language.md](report-language.md) holds that decision and its cards.

## Later cards, not registered in this form

1. Now T3-REPORT-EXPORT-CORE and T3-REPORT-EXPORT-FAILURES of the table above. One card had more than 120 lines.
2. Now T3-REPORT-EXPORT-WIRING of the table above.
3. Now T1-VERIFIED-REPORT-STAGING of the table above.
4. Now T1-REPORT-COPY-PROVIDER of the table above. The temporary read grant comes with the intents of Open and Share.
5. The screens of T3-REPORT-EXPORT-UI, in this order. The first is T3-REPORT-PAGE of the table above.
   - Now T3-REPORT-SHEET-STATE and T3-REPORT-SHEET of the table above. The row opens the sheet, not the page, as line 1039 of `context/DESIGN.md` says.
   - Open on the report page, with the sentence that a copy leaves the app: now T3-REPORT-HAND-OFF-STATE, T3-REPORT-MAKING-BACK and T3-REPORT-PAGE-OPEN of the table above. This is a temporary part of lines 860 and 1172 of `context/DESIGN.md`.
   - Now T3-REPORT-SHEET-SHARE of the table above, on the sheet. Decision of 2027-01-01: the report page shows Open, Save and Share together, with Open as the primary action. T3-REPORT-PAGE-ACTIONS, not registered yet, brings this after the card for Save.
   - Save on the report page, through the document picker of Android. About 90 lines. It writes the verified bytes to the document and says only that Android took them.
   - `REPORT_REEXPORT` with a choice of the quality, and its action `Export another` on the sheet.
   - Both audiences beside each other, together with the HTML of item 6.
6. The HTML export, and the export with private photos after a bound confirmation. Before HTML receipts exist, the check for a path that a receipt names must read both formats; T3-REPORT-RECEIPT-PUBLISH reads PDF receipts only.

## Where each requirement of T3-REPORT-EXPORT-CORE goes

| Old item | New place | Change |
|---|---|---|
| R1, A6 either audience may include private photos after an explicit confirmation; it is bound to audience, content version and photo set, and each change needs a new one; the UI cannot make the value itself | later card 6 | moved whole; until then every export leaves private photos out |
| R2 both renderers get the same ReportContent of one projection | T3-REPORT-EXPORT-CORE R1 projects once and gives that value to T3-REPORT-PDF-WRITE; later card 6 gives the same value to the HTML renderer | split by format |
| R3, A8 only the core makes a VerifiedReportArtifact, after it verified the reopened file (bytes, size, SHA-256, type), the fingerprint and the format-aware receipt; a raw File, path, MIME type, hash or Boolean cannot replace it | T3-REPORT-FILE-VERIFY R1 and T3-REPORT-FILE-PUBLISH R1, R2 for the file; T3-REPORT-RECEIPT-PUBLISH R1, R2, R4 for the receipt and the type; T3-REPORT-EXPORT-CORE R5: only the artifact of the publisher, which verified the format-aware receipt and the fingerprint, leaves the export service, and no raw substitute can | kept |
| A1 one projection, same fingerprint and integrity labels | T3-REPORT-FINALIZED-READ A1 for the data hash, T3-REPORT-RECEIPT-PUBLISH R1 for the fingerprint, later card 6 for the comparison of both formats | split by format |
| A2 temporary file, close, reopen, verify, atomic publish, receipt | T3-REPORT-FILE-PUBLISH R1, T3-REPORT-RECEIPT-PUBLISH R1; later card 6 uses both for HTML | changed in one point: the fingerprint is part of the file name and of the artifact, and is not read back from the PDF bytes, which do not hold it |
| A3 four PDF qualities, HTML with NONE, both formats and audiences side by side | T3-REPORT-RECEIPT-REPEAT A1 for audience and quality (the test uses two of the four), later card 6 for HTML | split by format |
| A4 idempotent retry, stale temporary files, earlier artifacts survive a failure | T3-REPORT-RECEIPT-REPEAT A1, A2 for the retry; T3-REPORT-FILE-PUBLISH A2, A3, A4 for the temporary files and the earlier file; T3-REPORT-RECEIPT-PUBLISH A2, A3 and T3-REPORT-RECEIPT-REPEAT A1 for the earlier artifact | kept |
| A5 excluded content is absent from the files; no claim of delivery or backup | T3-REPORT-PDF-WRITE A1, T3-REPORT-RECEIPT-PUBLISH forbid; later card 6 for the HTML file | changed for the PDF: the test reads the drawn operations, because the Android document does not run on the JVM; the device check of T3-REPORT-EXPORT-WIRING reads the reopened file |
| A7 real reopened files of both formats hold the same content and none of the excluded text | the device check of T3-REPORT-EXPORT-WIRING for the PDF, later card 6 for HTML | moved; the PDF half needs an emulator |
| forbid: receipt before verification, own projection in a renderer, delivery claims, deletion of the last verified file | forbid lists of T3-REPORT-FILE-PUBLISH, T3-REPORT-RECEIPT-PUBLISH, T3-REPORT-RECEIPT-REPEAT and T3-REPORT-PDF-WRITE | kept |
| forbid: network and cloud accounts | T3-REPORT-EXPORT-CORE forbids it, and T3-REPORT-EXPORT-WIRING adds no dependency; no card of this plan adds a network call | kept |
| forbid: an HTML quality, or an HTML receipt that opens the photo archive | later card 6 | moved |
| doc_sync DATABASE-DESIGN, SECURITY, ADR-0007 | a docs card after T3-REPORT-EXPORT-WIRING | moved |

## Where each requirement of T3-REPORT-EXPORT-UI goes

The card holds the whole workflow of the report on the screen. It is superseded as T2-CAPTURE-UI is in [capture-2.md](capture-2.md): it keeps `status: todo` and changes no line now.
The revision that registers the last card of item 5 sets its `superseded_by` and moves the depends_on of T7-SMOKE-POLISH, its one open dependent.

| Old item | New place |
|---|---|
| A1 PDF in Medium quality is the default | T3-REPORT-PAGE-STATE R1 |
| A1 HTML without a quality; a change of the format keeps the state of each audience | item 6 with the last card of item 5 |
| A2 Generating, Ready or Failed for each audience, with at most one recovery action | T3-REPORT-PAGE-STATE R2 to R6, T3-REPORT-PAGE R4 |
| A2 the privacy scope and the fingerprint on the page | not moved: the report prints both. The page of a private photo choice (item 6) shows the scope |
| A3 Open, Save and Share | T1-REPORT-COPY-PROVIDER, T3-REPORT-PAGE-OPEN, T3-REPORT-SHEET-SHARE, and the card for Save of item 5 |
| A4 no claim of delivery or backup | the forbid lists of T3-REPORT-PAGE-STATE and T3-REPORT-PAGE |
| A5 process restoration and a repeated tap | T3-REPORT-PAGE R5 and R6, T3-REPORT-PAGE-STATE R5 |
| A5 touch size, TalkBack, 200% text, dark and landscape | T3-FIELD-UX-ACCEPTANCE |
| A6, R1 the confirmation for private photos | item 6 |

## Where each point of T1-SHARE-SCREEN-PRIVACY goes

The card stays open, and T5-DIAGNOSTIC-EXPORT and T7-REMEDIATION keep it in their depends_on. One of its points has no card yet, see the table. The revision that settles this point decides how the card closes.

| Old point | New place |
|---|---|
| R1 only a verified report is shared, and no path, type or Boolean replaces it | T1-VERIFIED-REPORT-STAGING R5, T1-REPORT-COPY-PROVIDER R1 and R2 |
| R2 the provider maps the export folder only | T1-REPORT-COPY-PROVIDER R3, with the folder `reports/export/copies` |
| R2 each hand-off gives a content URI and a temporary read grant | T1-REPORT-COPY-PROVIDER R1 for the URI, T3-REPORT-HAND-OFF R2 and R3 for the grant |
| A1 the check of the merged manifest and of the paths | T1-REPORT-COPY-PROVIDER R3 and R7 |
| A2 an atomic copy of a PDF, compared after the close, under a random name | T1-VERIFIED-REPORT-STAGING R1, R2 and R4 |
| A2 the same for HTML | item 6 |
| A3 a changed source, a broken copy, a path that leads elsewhere, copies older than 24 hours | T1-VERIFIED-REPORT-STAGING R2, R3 and R4. The next copy deletes old ones, not the start of the app |
| A2, A3 a report that is still being written is refused, with a test | no card yet. Decision of 2027-01-01: the requirement becomes that a copy has exactly the bytes of the receipt, or there is no copy |
| A3 no file URI and no lasting grant | the forbid lists of T1-REPORT-COPY-PROVIDER and T3-REPORT-HAND-OFF |
| doc_sync ADR-0006, SECURITY and the task board | a docs card after the card for Save |

## Decisions of this plan

- The content fingerprint is part of the file name. The receipt table has no column for it, and its schema file is frozen.
- One receipt stands for each inspection, audience, format and quality. When the content changes after an export, for example through a supplement, the same audience and quality give `ReceiptTaken` and nothing is overwritten. T3-REPORT-EXPORT-AFTER-SUPPLEMENT changes that: the report gets a new file and a new receipt. The earlier file stays, and the earlier receipt keeps each value but its inspection id.
- The table does not check the path of a receipt. A report whose path another PDF receipt names gives `ReceiptTaken` before a file is written.
- The PDF comes first, because ADR-0007 makes it the default and HTML optional.
- Report files stay in the private files folder of the app, under `reports/`.

## Known data that no report accepts

The projector refuses the whole report for a photo time of zero or less (issue #759). T3-IMPORT-PANORAMA-EXIF-TIME stops new rows with such a time and changes no stored row.
The projector also refuses a photo of an item that was suppressed after the photo. No product code suppresses an item yet. This needs a decision before a screen does.

## Open for the owner

1. The room names and status texts of T3-REPORT-WORDING.
2. An update query for a receipt in `ReportInterchange.sq`, so that a report can be exported again after a supplement. Closed by the rulings of 2026-12-25: one new query, without a migration, with the exact text in section Frozen text of T3-REPORT-EXPORT-AFTER-SUPPLEMENT. The earlier receipt stays.
3. The name of the tenant on the report. The first release prints none.
