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

Both cards change pinned digests of `ReportHtmlStreamTest`. T3-REPORT-SIGNATURE-LINES waits for the other card and holds the values after it.
Each card shows the text to which its digests belong. A lane that writes another text derives them again as T3-REPORT-HTML-STATUS-WIDTH describes.

## Decisions of this plan

- A signature is written by hand on a printed tenant report. Line 14 of `docs/inspection-app-requirements.md`, decided by the owner, says that the tenant signs nothing. The cards read it as: the tenant signs nothing in the app, and the printed copy has a place for a pen. The line itself stays as it is.
- The printed words stand in `ReportWording`, so that both formats have the same words and a further language stays possible.
- A card that changes the content or its fingerprint merges before the first screen that exports a report. The fingerprint is part of the file name, and an exported file does not change later. The core part of the export does not have to wait.

## Rulings of the owner, 2026-12-25

The signature block has six fields and the sentence "Sign only if you agree with this report." A time prints as "22 Dec 2026, 09:00", with "New Zealand time" stated once. The disclaimer gets the sentence "This report is for general reference only."

## Later cards, not registered in this form

Readable words in place of code names, a readable form of the times, the disclaimer with "for general reference only", labels and the order of the room photos in the PDF, and the size of the decoded photos in the PDF.
