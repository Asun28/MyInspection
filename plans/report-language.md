---
slug: report-language
title: A report prints English only, and its texts can take a further language later
spec: docs/adr/0007-report-interchange.md
size: T0
status: draft
created: 2026-12-24T00:00:00Z
---

# Report language

The owner ruled on 2026-12-24, in the orchestrating session: a report prints English only, and the design leaves room for other languages.
The ruling replaces the bilingual report requirement. It does not ask for a language picker or for a translation file.

## What exists on 4c9986b5

- `BilingualText(en, zh)` holds each fixed text of a report and refuses an empty Chinese text.
- The PDF composer and the HTML renderer print both texts of each pair. The composer also joins both texts in one line at five places: room status rows, the cover marker, summary rows, the location of a remediation and the import source.
- The semantic fingerprint covers both texts, the Chinese disclaimer included.
- The native `data_hash` covers the template content hash and no label text. A finalized inspection does not change.
- The PDF writer and the HTML renderer exist. No product code joins them to a stored inspection, and no table stores a semantic fingerprint. Only debug device evidence holds one.

## Decision

A fixed text is `ReportText(en, translations)`: a required English value, and optional translations by language tag.
`ReportContentProjector` settles the language of the content, as it settles audience and privacy. It keeps the English text and drops each translation, so the content and its fingerprint hold no text that a reader does not see.
The headings are not part of the content. Each renderer has its own, and one function of each renderer chooses their English text.
A missing translation prints English.

| Form | Result |
|---|---|
| English and translations by tag, settled in the projection | chosen |
| The pair with one switch in the renderers | refused: a third language changes each constructor, a missing translation throws, and a changed translation that nobody sees changes the fingerprint |
| Plain strings after the projection | refused now: it changes the type of each content and layout field and most report tests. It stays possible later |
| The pair with an optional Chinese text | refused: it takes no third language |

## What stays as it is

- The template files keep their Chinese texts. The content hash of a template is the SHA-256 of its file bytes, and the native `data_hash` covers that hash.
- The phrase file keeps its Chinese texts. No report prints them. Its loader asks for them until T6-CONTENT-ENGLISH-ONLY.
- The frozen columns `text_zh` and `zh` and the backup format stay. Content without a Chinese text stores an empty one. The import still matches Chinese item names of a DOCX report.
- Free text prints as the user typed it. The report font, its fallback and the checks for Chinese characters in the device acceptance and in T7-SMOKE-POLISH stay for that reason.
- Font sizes and line heights depend on the text style and not on the language.
- The Chinese headings in the renderers stay in the code as translations that nothing prints. `TextLanguage` and the fields of `DocumentPlan` keep their types.
- Test inputs, the end-to-end harness and the debug probes can still build a text with two languages.
- The tenant notice and the reminder notification keep both languages. The ruling is about reports.

## Cards, in order

| Card | Result | Needs | Prototype lines |
|---|---|---|---|
| T3-REPORT-TEXT-TYPE | the type `ReportText`; no printed text and no fingerprint changes | none | 67 |
| T3-REPORT-PDF-ENGLISH-TEXTS | the PDF prints each fixed text in English | T3-REPORT-TEXT-TYPE | 107 |
| T3-REPORT-PDF-ENGLISH-LINES | the joined lines of the PDF are English | T3-REPORT-PDF-ENGLISH-TEXTS | 101 |
| T3-REPORT-HTML-ENGLISH | the HTML prints each fixed text in English | T3-REPORT-PDF-ENGLISH-LINES | 53 |
| T3-REPORT-CONTENT-ENGLISH | no translation is in the content or in the fingerprint | T3-REPORT-HTML-ENGLISH | 102 |

The last four cards share test files, so they run one after another.
T3-REPORT-WORDING needs T3-REPORT-TEXT-TYPE only. Of the cards in [report-export-core.md](report-export-core.md), T3-REPORT-ROOMS-READ and the cards after it wait for T3-REPORT-WORDING. The cards for photos, files and receipts wait for no card of this plan.
T3-REPORT-EXPORT-CORE waits for T3-REPORT-CONTENT-ENGLISH. Otherwise a stored file name can hold a fingerprint with Chinese texts.

## New content of the app
The owner ruled on 2026-12-24: new templates, phrases and repair texts need no Chinese text. Tenant notices and reminders stay in both languages.
T6-CONTENT-ENGLISH-ONLY takes the check for a Chinese text out of the two loaders. It also keeps a blank Chinese text out of a report. It comes after T3-REPORT-ROOMS-READ, and a prototype changes 81 lines.
The texts of T6-TEMPLATES-REST, T6-HHC and T7-REMEDIATION still ask for both languages. This ruling replaces that part of them. The three cards are older than the card form of today and must be rewritten before a lane can start them. The rewrite takes the Chinese text out and lets T6-TEMPLATES-REST and T6-HHC depend on T6-CONTENT-ENGLISH-ONLY.

## To add a language later

1. Add the translations: in the wording, in the headings of both renderers, and for the items of a template by `stable_id`. Some texts are English strings outside the two functions of step 3: the marker and the five import source labels of the PDF, and the photo descriptions of the HTML.
2. Give the projection the language of the report. Put that language in `ReportContent`, so that the fingerprint covers it and both renderers read it.
3. Choose the headings of both renderers by that value, in `bilingualRuns` and in `bilingual`. Set the `lang` attribute of the HTML and the `TextLanguage` of the PDF runs from the language of the text that prints: a text that falls back to English is marked as English. Check the font and the line box for the script.
