# PDF device acceptance: real80 at four qualities on a physical phone

Delivered by `T3-PDF-DEVICE-ACCEPTANCE`. A debug-only runner drives the delivered composer, program builder and
Android executor over the fixed real80 input of `T3-PDF-DEVICE-FIXTURE` at LOW, MEDIUM, HIGH and EXTRA_HIGH.
All four exports succeeded on the phone without OOM. Every manual check below is PASS.
This document does not claim receipt-side fingerprint checks, atomic publication or reopen verification (EXPORT-CORE).

## Code

- `PdfDeviceAcceptanceRunner.kt` (debug): composes one `DocumentPlan` with the injected measurer, then builds and
  executes one `PdfRenderProgram` per `PdfExportQuality` entry in order. It writes only `<quality>.pdf` in its
  output folder. Each quality first passes three identity checks, each against its own fixed value:
  `program.identity.dataHash` == fixed native `data_hash` (`[FIXTURE-PROGRAM-DATA-HASH]`),
  `program.identity.semanticFingerprint` == fixed fingerprint (`[FIXTURE-PROGRAM-FINGERPRINT]`), and the last
  text op of each page == `<first 12 of data_hash> · <n>/<pages>` (`[FIXTURE-FOOTER]`). The two digests are
  never compared with each other.
- Fewer than 80 distinct descriptor photos is refused before any document starts (`[FIXTURE-RUNNER-INCOMPLETE]`).
  Missing authorization, categories, files or bytes are refused earlier by the delivered preflight.
- A7: `openVerified` reads each `FixturePhotoDescriptor.file` through one `NOFOLLOW_LINKS` channel on every open.
  It re-hashes the bytes against `contentHash` and refuses a mismatch (`[FIXTURE-SOURCE-DRIFT]`) before the bridge
  receives a byte. The bridge opens each source twice (bounds, decode), so each open is checked.
- A failed export is recorded with its exception and its partial file is deleted; the run continues.
- `PdfDeviceAcceptance.openItems` lists what blocks an acceptance-complete claim: a missing or failed quality
  record, a PDF page count that differs from the program, or a manual check with no conclusion or FAIL.
  Nameplate readability FAIL is allowed at LOW and MEDIUM only. An empty list is the only complete result.
- `AndroidPdfDeviceAcceptance.kt` (debug): the launcher action "运行 real80 四档 PDF 验收" in
  `PlatformSpikeActivity`. It reads `<external files>/real80/` only through `AndroidFixtureManifestReader`, writes
  `<external files>/pdf-device-acceptance/records.json`, and counts pages with `PdfRenderer`. There is no
  main-source or release entrypoint. It touches no inspection, media record or receipt.

## Device run (2026-12-21, run 2)

- Device: samsung SM-A346E, Android 13, API 33, adb serial ending 8MXA.
- Before install: `nz.myinspection.app` was a DEBUGGABLE debug build, versionCode 1, versionName 0.1.0, signed by
  `CN=Android Debug` (cert SHA-256 `9359bc3a…be7ff7`). The new APK has the same cert and versionCode, so
  `adb install -r` kept the app data. 100 GB was free. No uninstall, data clear or `pm clear` was run.
- APK: `app-debug.apk` SHA-256 `5ca04f9b0e9e9e9b98d4534c19d9ce12f485d5707813c001b67c41da64916421`, built from
  commit `879ba73a` with a clean tree. The device recorded the same APK digest in `records.json`.
- Fixture: `manifest-approved-20260917.json`, SHA-256 `8721160680e73a2ce3570666ac416e31515bbd16fefb2a106e180790884ccad5`.
  Only the manifest and its 80 named photos were pushed. The 80 device-side SHA-256 values equal the local ones.
- Fixed values: native `data_hash` `f8573b3252196b7ac36201755a2e6dbb9fcd91b2485899679aa5230c32751023`;
  semanticFingerprint `af17258a955afaa0dc73bab853db8ed9fa2424b043274f31bafa01c974a7287c`. `PdfDeviceFixture.build`
  and the runner accepted both for all four programs.

| Quality | dpi inline/appendix | PDF bytes | PDF SHA-256 | Pages program/PDF | Elapsed ms |
|---|---|---|---|---|---|
| LOW | 96/120 | 191,022,371 | `a95c9ae3fb9be7805fd733f2565ad779bc48d3fc7d67f696155307c5ecd569ab` | 64/64 | 23,244 |
| MEDIUM | 120/160 | 476,647,847 | `60da1ab38f8fe2e84dcee485f9e4f1a833dbbcfc765055922639beef4076ab88` | 64/64 | 41,950 |
| HIGH | 150/200 | 575,896,558 | `4ceb1a03da7bea21054b958201e9ad4dddcc0bca3ebcba0859a38894300c7027` | 64/64 | 48,028 |
| EXTRA_HIGH | 200/300 | 731,378,310 | `9c33e470180bc4aefccf4f4808af03640491d600807c084e343c289d58320b7c` | 64/64 | 59,256 |

The host re-hashed the four pulled PDFs and got the same digests.

| Quality | inSampleSize count (size:ops) | Largest decoded bytes on a page | Samples | Sampled max bytes | PSS start/end bytes |
|---|---|---|---|---|---|
| LOW | 1:13 2:72 4:26 8:46 16:3 | 19,894,336 | 464 | 473,094,984 | 109,923,328 / 108,695,552 |
| MEDIUM | 1:72 2:19 4:51 8:17 16:1 | 77,280,000 | 835 | 1,177,790,496 | 115,596,288 / 111,599,616 |
| HIGH | 1:83 2:18 4:46 8:12 16:1 | 77,280,000 | 955 | 1,409,264,112 | 117,964,800 / 112,169,984 |
| EXTRA_HIGH | 1:89 2:27 4:41 8:3 | 309,120,000 | 1,177 | 2,140,984,448 | 116,155,392 / 113,393,664 |

Each quality has 160 image ops: 80 inline and 80 appendix placements of the 80 distinct photos.
The sample sizes come from `PdfImageSampling` over device-read bounds.

### Memory method

- On the device: a sampler thread reads `Debug.getNativeHeapAllocatedSize()` plus Java heap in use every 50 ms.
  The value is the sampled maximum, not a continuous peak. PSS is read only at the start and end checkpoints.
- On the host: `dumpsys meminfo <pid>` every 2-3 s, 71 samples over the run. Maximum TOTAL PSS 2,215,696 KiB;
  maximum Native Heap 2,131,190 KiB, both during EXTRA_HIGH.
- No-OOM evidence: all four records have no failure; logcat of run 2 has 0 `OutOfMemoryError` lines; the process
  (pid 31040) was still alive after `records.json` was written.
- Run 1 failure exit, kept as evidence: run 1 wrote LOW and MEDIUM, then the runner hashed `medium.pdf` with
  `readBytes()`. That 476,647,864-byte Java allocation threw `OutOfMemoryError` and the process died. The PDF
  export itself had finished. The runner now hashes in 64 KiB chunks. Run 1 output is not used as evidence.

### Size

Bytes rise at each step: 191.0 MB < 476.6 MB < 575.9 MB < 731.4 MB. The total decoded pixels rise with them
(102,254,468 / 263,758,314 / 322,930,902 / 437,037,224). No adjacent exception needs per-image evidence.
Observation for EXPORT-CORE: PdfDocument stores the sampled pictures nearly uncompressed, so even LOW is 191 MB.

## Footer and identity (A5)

The host extracted the text layer of every page with PyMuPDF 1.27.1. In each quality, 64 of 64 pages end with
`f8573b325219 · <n>/64`. The text layer is byte-identical across the four qualities.
`program.identity.dataHash` and `semanticFingerprint` matched their fixed values; otherwise the run would have
stopped with a `[FIXTURE-PROGRAM-*]` refusal.

## Manual checks (A4)

The agent inspected the pulled PDFs (rendered with PyMuPDF), as the card authorizes. Evidence images stay in the
lane folder outside Git; their SHA-256 values identify them.

| Check | LOW | MEDIUM | HIGH | EXTRA_HIGH | Evidence |
|---|---|---|---|---|---|
| CJK complete | PASS | PASS | PASS | PASS | p1 and p64 render with no missing glyph (`cjk-p1.png` `fcd1aef1…`, `cjk-p64.png` `95b18cab…`); 397 CJK characters per PDF, 0 U+FFFD, `DroidSansFallback` embedded |
| Nameplate readable | PASS | PASS | PASS | PASS | appendix 4.1.08 "Nur für Wechselstrom" (`np-4108.png` `57eb1adb…`); appendix 4.1.02 table and warning print (`np-4102z.png` `c7d87a80…`, `np-4102f.png` `52d2deee…`) |
| No OOM | PASS | PASS | PASS | PASS | records, logcat and process evidence above |
| Appendix references | PASS | PASS | PASS | PASS | each of the 80 references appears on exactly 2 pages, inline before p24 and appendix from p24; p58 captions 4.1.08 and 4.1.09 under their plates (`appendix-p58.png` `11cafe83…`) |

Observation: on inline thumbnails (`np-inline.png` `1183bc1c…`) the small print of 4.1.08 is marginal at LOW and
clear at HIGH and EXTRA_HIGH. The appendix plate is the evidence copy, and it is readable at every quality.
Appendix linkage is the shared `photo.reference` text; the program has no clickable links or return pages.

Under the `PdfDeviceAcceptance.openItems` rules (proved by the JVM test), these 16 conclusions and the four records
leave no open item. That function was not run on these conclusions. On the device, with no conclusions recorded,
`records.json` lists 16 open items, so the app itself never claims acceptance.

## JVM tests and guard sweep

`PdfDeviceAcceptanceTest` runs the real runner over 80 synthetic rows that pass the real preflight, with a fixed
measurer and a recording document. Fakes attest nothing about the device. Behavioural RED (commit `874d52ab`): all
6 tests failed against a stub that ran LOW only, skipped every guard and returned no open item.

Each guard was loosened in turn and the test file run:

| Mutation | Failing test |
|---|---|
| M1 iterate 3 qualities | `runner exports LOW MEDIUM HIGH and EXTRA_HIGH in turn…`, `acceptance stays open…` |
| M2 no incomplete-fixture guard | `runner refuses an incomplete fixture…` |
| M3 no data-hash check | `each label is checked against its own fixed value…` (FOOTER refusal came instead) |
| M4 no fingerprint check | `each label is checked against its own fixed value…` |
| M5 no footer check | `a drawn footer that is not the fixed 12-character prefix is refused` |
| M6 no re-hash on open | `a photo whose bytes changed after preflight is refused before it is drawn` |
| M7 HIGH readability optional | `acceptance stays open…` |
| M8 no page-count check | `acceptance stays open…` |

Equivalent: the `SOURCE-UNKNOWN` refusal. With 80 descriptors built from the same content, every program photo
id has a descriptor; a lookup failure would still fail the export, with only the message changed.
