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
| T3-REPORT-WORDING | room names and status glossary | none | 86 |
| T3-REPORT-ROOMS-READ | rooms, items and photos from the database | T3-REPORT-WORDING | 107 |
| T3-REPORT-FINALIZED-READ | the complete report input, checked against the stored data hash | T3-REPORT-ROOMS-READ | 114 |
| T3-REPORT-FILE-PUBLISH | a verified report file, moved into place atomically | none | 117 |
| T3-REPORT-RECEIPT-PUBLISH | the receipt and the typed VerifiedReportArtifact | T3-REPORT-FILE-PUBLISH | 115 |
| T3-REPORT-PDF-WRITE | PDF bytes from a projected report | none | 98 |

T3-REPORT-WORDING, T3-REPORT-FILE-PUBLISH and T3-REPORT-PDF-WRITE share no file and can run at the same time.

## Later cards, not registered in this form

1. T3-REPORT-EXPORT-CORE, rewritten: `ReportExports.exportPdf(inspectionId, audience, quality)` in `:core` joins the reader, the projection and the publisher. A prototype changes 82 lines.
2. The `:app` wiring: `AppServices` holds `ReportExports`, with the photo stream of the media root and the report font. `AppComposition.compose` has callers in the debug probe and in three test classes, and each needs the new argument.
3. The share staging of a VerifiedReportArtifact (the first cut that T1-SHARE-SCREEN-PRIVACY names). It belongs in `:core`, because the path of the artifact is internal there.
4. The FileProvider and the temporary read grant (the rest of the share half of T1-SHARE-SCREEN-PRIVACY). It needs a check on a phone or an emulator.
5. The report actions on the property page (T3-REPORT-EXPORT-UI, split by screen part). It needs a finalize screen first.
6. The HTML export, and the export with private photos after a bound confirmation.

## Where each requirement of T3-REPORT-EXPORT-CORE goes

| Old item | New place | Change |
|---|---|---|
| R1, A6 either audience may include private photos after an explicit confirmation; it is bound to audience, content version and photo set, and each change needs a new one; the UI cannot make the value itself | later card 6 | moved whole; until then every export leaves private photos out |
| R2 both renderers get the same ReportContent of one projection | later card 1 projects once and gives that value to T3-REPORT-PDF-WRITE; later card 6 gives the same value to the HTML renderer | split by format |
| R3, A8 only the core makes a VerifiedReportArtifact, after it verified the reopened file (bytes, size, SHA-256, type), the fingerprint and the format-aware receipt; a raw File, path, MIME type, hash or Boolean cannot replace it | T3-REPORT-FILE-PUBLISH R1, R2 for the file; T3-REPORT-RECEIPT-PUBLISH R1, R2, R5 for the receipt and the type; later card 1: the export service verifies the format-aware receipt and the fingerprint before it gives out the artifact, and refuses a raw substitute | kept |
| A1 one projection, same fingerprint and integrity labels | T3-REPORT-FINALIZED-READ A1 for the data hash, T3-REPORT-RECEIPT-PUBLISH R1 for the fingerprint, later card 6 for the comparison of both formats | split by format |
| A2 temporary file, close, reopen, verify, atomic publish, receipt | T3-REPORT-FILE-PUBLISH R1, T3-REPORT-RECEIPT-PUBLISH R1; later card 6 uses both for HTML | changed in one point: the fingerprint is part of the file name and of the artifact, and is not read back from the PDF bytes, which do not hold it |
| A3 four PDF qualities, HTML with NONE, both formats and audiences side by side | T3-REPORT-RECEIPT-PUBLISH A2 for audience and quality (the test uses two of the four), later card 6 for HTML | split by format |
| A4 idempotent retry, stale temporary files, earlier artifacts survive a failure | T3-REPORT-FILE-PUBLISH A2, A3 and T3-REPORT-RECEIPT-PUBLISH A1, A2, A3 | kept |
| A5 excluded content is absent from the files; no claim of delivery or backup | T3-REPORT-PDF-WRITE A1, T3-REPORT-RECEIPT-PUBLISH forbid; later card 6 for the HTML file | changed for the PDF: the test reads the drawn operations, because the Android document does not run on the JVM; later card 2 checks the reopened file on a device |
| A7 real reopened files of both formats hold the same content and none of the excluded text | later card 2 for the PDF, later card 6 for HTML | moved; the PDF half needs a phone or an emulator |
| forbid: receipt before verification, own projection in a renderer, delivery claims, deletion of the last verified file | forbid lists of the three publish and write cards | kept |
| forbid: network and cloud accounts | later cards 1 and 2 keep it; no card of this plan adds a network call | kept |
| forbid: an HTML quality, or an HTML receipt that opens the photo archive | later card 6 | moved |
| doc_sync DATABASE-DESIGN, SECURITY, ADR-0007 | a docs card after later card 2 | moved |

## Decisions of this plan

- The content fingerprint is part of the file name. The receipt table has no column for it, and its schema file is frozen.
- One receipt stands for each inspection, audience, format and quality. When the content changes after an export, for example through a supplement, the same audience and quality give `ReceiptTaken` and nothing is overwritten.
- The PDF comes first, because ADR-0007 makes it the default and HTML optional.
- Report files stay in the private files folder of the app, under `reports/`.

## Known data that no report accepts

The projector refuses the whole report for a photo time of zero or less (issue #759). T3-IMPORT-PANORAMA-EXIF-TIME stops new rows with such a time and changes no stored row.
The projector also refuses a photo of an item that was suppressed after the photo. No product code suppresses an item yet. This needs a decision before a screen does.

## Open for the owner

1. The room names and status texts of T3-REPORT-WORDING.
2. An update query for a receipt in `ReportInterchange.sq`, so that a report can be exported again after a supplement. The file is frozen, so this needs a version review. It needs no migration.
3. The name of the tenant on the report. The first release prints none.
