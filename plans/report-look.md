---
slug: report-look
title: The look and the words of the printed report, after the first look at real pages on 2026-12-24
spec: docs/adr/0007-report-interchange.md
size: T0
status: draft
created: 2026-12-25T00:00:00Z
---

# Report look

On 2026-12-24 a report with made-up data was printed with the Android PDF writer and with the HTML renderer, and each page was looked at.
This plan holds the cards that repair the faults of that look. [report-export-core.md](report-export-core.md) holds the way from the database to a file, and [report-language.md](report-language.md) the language of a report.

## Cards, in order

| Card | Result | Needs | Prototype lines |
|---|---|---|---|
| T3-REPORT-HTML-PHONE-ITEMS | on a phone each item of the HTML is a block, with whole words in its name and its notes and photos below it | none | 48 |
| T3-REPORT-SIGNATURE-LINES | the tenant report ends with name, signature and date for landlord and tenant, each with a line | T3-REPORT-HTML-PHONE-ITEMS | 78 |
| T3-REPORT-READABLE-TIMES | a time prints as "22 Dec 2026, 09:00", each format names New Zealand time once, and the disclaimer says that the report is for general reference only | T3-REPORT-SIGNATURE-LINES | 82 |
| T3-REPORT-READABLE-WORDS | both formats print words in place of code names such as NOT_APPLICABLE and LANDLORD | T3-REPORT-READABLE-TIMES | 106 |
| T3-REPORT-PDF-LABELS | the PDF labels a remediation, its urgency in a word and a supplement, names the place in each appendix caption, and prints all photos of a room before its items | T3-REPORT-READABLE-WORDS | 97 |
| T3-PDF-PHOTO-SAMPLE-SIZE | the PDF decodes a photo at the size that the fitted picture needs. A landlord report of 14 MB at Medium becomes one of 5 MB | none | 45 |

The first five cards share files and go one after another. The first four change pinned digests of `ReportHtmlStreamTest`. Each holds the values after the card before it.
T3-PDF-PHOTO-SAMPLE-SIZE has files of its own and can go at any time.
Each card shows the text to which its digests belong. A lane that writes another text derives them again as T3-REPORT-HTML-STATUS-WIDTH describes.

## Cards after the device check of 2026-12-28 (issue #888)

The device check of T3-REPORT-EXPORT-WIRING made the first PDF from database rows. The look at its 18 pages found six faults. The first three cards repair five of them. The last one names the room again on each page that continues it:

| Card | Result | Needs | Prototype lines |
|---|---|---|---|
| T3-REPORT-PDF-SUMMARY-TEXT | the cover says what the document is and names the template in words, the summary gives the note of each adverse item, and a report without one has no empty summary page | none | 88 |
| T3-REPORT-PDF-PHOTO-LEFT | a photo stands at the left edge above its caption, and a search finds a word with fi or fl | none | 70 |
| T3-REPORT-PDF-HEADINGS | bold headings, room names and item names, a heading of 16 points, and a gap above each room | T3-REPORT-PDF-SUMMARY-TEXT, T3-REPORT-PDF-PHOTO-LEFT | 93 |
| T3-REPORT-PDF-ROOM-CONTINUED | a page that continues a room starts with the name of the room and "(continued)" | T3-REPORT-PDF-HEADINGS | 99 |

They merge before the first page that makes a report (T3-REPORT-PAGE of [report-export-core.md](report-export-core.md)), because a stored PDF does not change later.
Fault 6, the wording of the published Routine template, version 2, needs no card. A new wording goes into the next version of the template.
Two small things stay without a card: the glossary on a page of its own, and the label of the hash in the footer.

## Decisions of this plan

- A signature is written by hand on a printed tenant report. Line 14 of `docs/inspection-app-requirements.md`, decided by the owner, says that the tenant signs nothing. The cards read it as: the tenant signs nothing in the app, and the printed copy has a place for a pen. The line itself stays as it is.
- The printed words stand in `ReportWording`, so that both formats have the same words and a further language stays possible.
- A card that changes the content or its fingerprint merges before the first screen that exports a report. These are T3-REPORT-SIGNATURE-LINES and T3-REPORT-READABLE-TIMES. The fingerprint is part of the file name, and an exported file does not change later. The core part of the export does not have to wait.

## Rulings of the owner, 2026-12-25

The signature block has six fields and the sentence "Sign only if you agree with this report." A time prints as "22 Dec 2026, 09:00", with "New Zealand time" stated once. The disclaimer gets the sentence "This report is for general reference only."
The form of a time replaces the ruling of 2026-12-23 (`2026-12-22T09:00:00+13`), which T3-REPORT-TIME-NZ carried out.

## Not in these cards

- The Android PDF writer stores each picture almost without compression (issue 686). T3-PDF-PHOTO-SAMPLE-SIZE makes the pictures smaller and does not change how they are stored.
- Small faults of the look without a card: the words of the PDF footer, a label for the tenancy in the PDF, and a mark on a block that goes on after a page break.
