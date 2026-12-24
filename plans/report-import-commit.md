---
slug: report-import-commit
title: Split of T3-REPORT-IMPORT-COMMIT into ten loop cards
spec: docs/adr/0007-report-interchange.md
size: T2
status: draft
created: 2026-12-09T00:00:00Z
---

# Plan: Split of T3-REPORT-IMPORT-COMMIT into ten loop cards (from docs/adr/0007-report-interchange.md)

## 1. Goal and boundaries
Goal: deliver the reviewed report commit of `T3-REPORT-IMPORT-COMMIT` as ten cards.
Each card changes at most 150 lines, with at least 25% headroom over a measured sketch, and runs through the aidlc loop.
Owner exception of 2026-12-12: T3-IMPORT-COMMIT-COMMITTER has budget 168, 125% of a measured sketch of 134 lines; the owner amended it to 180 during the run for the repair of R3 decision 3.
Owner exception of 2026-12-12: T3-IMPORT-COMMIT-LOCK has budget 178, 125% of a measured sketch of 142 lines; the owner kept cross-process exclusion and allowed 178 before the run.
The design source is ADR-0007, section Native Routine draft, and the delivered planner and schema cards.
The cards hold the requirements, acceptance and DoD.
In scope: the pure commit plan, the live recheck, the draft transaction, photo staging with a durable marker, discard and marker recovery, the committer and its lock, the history proof, and the Android encoder, publisher and factory.
Cut: DOCX extraction, mapping UI, export rendering, history comparison UI, backup format v2, the import screens and the moment the app runs recovery (T3-REPORT-IMPORT-UI A5), any change to a `.sq` or `.sqm` file.
Success: every old acceptance clause has exactly one owning new card item, and all ten cards merge.

## 2. Minimal acceptable loop
T3-IMPORT-COMMIT-PLAN, T3-IMPORT-COMMIT-LIVE-CHECK and T3-IMPORT-COMMIT-DRAFT-TX together write one reviewed draft and its receipt in one transaction.

## 3. Tech stack
none this version

## 4. Directory structure
none this version

## 4.5 Module design
- `:core` `nz.myinspection.core.report.importing.commit` (new):
  - `ImportCommitPlan` is pure. It takes a READY review, its current preview, the manifest and the source byte size. It builds the mapping receipt with `ImportMappingReceipt.create` and holds detached, unmodifiable copies of the rated items and reviewed photos.
  - `recheckImportContext` reads the live database inside the caller's transaction.
  - `ImportDraftWriter` runs one transaction: recheck, `InspectionRepository.createInspection` with a preallocated id, `setItemStatus` per rated item, one `photo` row per reviewed photo, then `insertImportReceipt`.
  - `ImportMediaStaging` verifies each photo's bytes against its source digest, writes the marker whole, then stages each photo in the attempt directory and publishes it through two ports: `ImportPhotoEncoder` and `ImportPhotoPublisher`.
  - `ImportCommitRecovery` discards an attempt and resolves each marker. `ImportCommitter` orders the steps under one exclusive lock.
- `:core` `nz.myinspection.core.capture.InspectionRepository`: `createInspection` gains an optional preallocated inspection id. Every existing call site keeps its behaviour.
- `:app` `nz.myinspection.app.media`: `ImportPhotoJpegEncoder` (bitmap steps behind `ImportBitmapOps`, testable on the JVM) and `ImportPhotoPublishing`. The publisher stays in this package because `MediaSurfaceTest` (T2-MEDIA-STORE-SURFACE) allows `MediaFileStore` references only here. The port passes a `File` and only `:core` constructs a `StagedFile`, so the publisher copies the file through `StreamFileStager` into the attempt directory, publishes the copy with `MediaFileStore.publishStaged` and deletes it.
- `:app` `nz.myinspection.app.importing`: `ReportImportCommits` builds the committer. Markers go to `<STAGING_METADATA>/report-import`, outside the media root. The durable root is the `STAGING_METADATA` location's `root.directory`, the no-backup root, not the staging directory.

## 5. Data model and state machine
No schema change. The cards use existing queries only: `insertImportReceipt`, `selectImportReceiptBySource`, `selectImportReceiptByInspection`, `photo.insert` and the capture queries.
A photo row stores `source = IMPORTED`, `privacy_flag` 1 for `TENANT_BELONGINGS` and 0 for `NO_TENANT_BELONGINGS`, `content_hash` = the source image SHA-256 (the import identity of `PhotoImportPipeline`), and `exif_time_ms` NULL. A photo on a `ROOM_PANORAMA` item is stored as the room photo, with no item id (T3-IMPORT-PANORAMA-EXIF-TIME).
Files of one attempt, in the order they appear:
1. `<markerDir>/<inspectionId>.import.tmp`, the marker before its atomic move.
2. `<markerDir>/<inspectionId>.import`, the marker: ASCII lines `MYINSPECTION-IMPORT-MARKER-1`, property id, inspection id, source SHA-256, then one photo id per line.
3. `<markerDir>/<inspectionId>.parts/`, the attempt directory: `<photoId>.src` source scratch and the staged JPEG temporaries.
4. The published photos at `photos/<property>/<inspection>/<photo>.jpg` under the media root.
`<markerDir>.lock`, beside the marker directory, is held by every commit and recovery.
Commit attempt states, decided by evidence:
- A lone marker temporary: no photo was published. Recovery deletes it.
- Marker, no receipt for its inspection: not committed. Recovery deletes the photos, the attempt directory, then the marker.
- Marker, receipt present: committed. Recovery deletes the attempt directory and the marker only.
- Marker that does not parse, or whose name differs from its inspection id: retained and reported.

## 6. Contracts and core interfaces
- `ImportCommitPlan.create(review, preview, manifest, sourceByteSize)` throws `ImportCommitRejected(code)`.
- `recheckImportContext(db, plan): ImportLiveRejection?` (internal).
- `ImportDraftWriter.write(plan, ImportDraftIds)` (internal) throws `ImportLiveRejected(code)` on a live change.
- `ImportCommitter.commit(plan, imageBytes: (part) -> ByteArray?): ImportCommitOutcome` (`Committed(inspectionId)` or `Rejected(reason)`) and `ImportCommitter.recover(): ImportRecoveryResult`; both throw `ImportCommitBusy` while another committer holds the lock.
- `scheduled_at` of the imported draft is the source report date at 12:00 Pacific/Auckland.
- The commit refuses, with a named code, a reviewed target that has a note and no status (`inspection_item.status` is NOT NULL) and a photo whose target has no status (the photo row would lose its item). It never drops either.

## Files that change
- plans/report-import-commit.md (new)
- specs/tasks/T3-IMPORT-COMMIT-PLAN.md, T3-IMPORT-COMMIT-LIVE-CHECK.md, T3-IMPORT-COMMIT-DRAFT-TX.md, T3-IMPORT-COMMIT-STAGING.md, T3-IMPORT-COMMIT-RECOVERY.md, T3-IMPORT-COMMIT-HISTORY.md, T3-IMPORT-COMMIT-COMMITTER.md, T3-IMPORT-COMMIT-LOCK.md, T3-IMPORT-COMMIT-ANDROID-ENCODER.md, T3-IMPORT-COMMIT-ANDROID-WIRING.md
- specs/tasks/T3-IMPORT-PANORAMA-EXIF-TIME.md (new, issues #757 and #759; it replaces T3-IMPORT-PANORAMA-ROOM-PHOTO and T2-PHOTO-EXIF-TIME-GUARD)
- specs/tasks/T3-REPORT-IMPORT-COMMIT.md (registration commit: superseded_by T3-IMPORT-COMMIT-ANDROID-WIRING)
- specs/tasks/T3-REPORT-IMPORT-UI.md (registration commit: depends_on moves from T3-REPORT-IMPORT-COMMIT to T3-IMPORT-COMMIT-ANDROID-WIRING; it also depends on T3-IMPORT-PANORAMA-EXIF-TIME, and its plan_ref is plans/report-import-ui.md)
- T4-COMPLIANCE-OVERRIDE-IMPORT does not depend on the old card and does not change.

## Order of work
The numbered order is a suggested schedule; depends_on in section 7 is binding.
1. The registration commit adds the ten cards, marks the old card superseded and moves the depends_on entry of T3-REPORT-IMPORT-UI.
2. T3-IMPORT-COMMIT-PLAN, then T3-IMPORT-COMMIT-LIVE-CHECK.
3. T3-IMPORT-COMMIT-DRAFT-TX and T3-IMPORT-COMMIT-STAGING, in parallel.
4. T3-IMPORT-COMMIT-RECOVERY, T3-IMPORT-COMMIT-HISTORY and T3-IMPORT-COMMIT-ANDROID-ENCODER, in parallel.
5. T3-IMPORT-COMMIT-COMMITTER, then T3-IMPORT-COMMIT-LOCK.
6. T3-IMPORT-COMMIT-ANDROID-WIRING, after T2-MEDIA-STORE-SURFACE has merged.
7. T3-IMPORT-PANORAMA-EXIF-TIME, before T3-REPORT-IMPORT-UI.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Budget (sketch) |
|---|---|---|---|---|---|
| T3-IMPORT-COMMIT-PLAN | MUST | pure commit plan, receipt, detached selections | - | W1 | 150 (118) |
| T3-IMPORT-COMMIT-LIVE-CHECK | MUST | live recheck; shared SQLite fixture | PLAN | W2 | 140 (110) |
| T3-IMPORT-COMMIT-DRAFT-TX | MUST | one transaction: draft, items, photo rows, receipt | LIVE-CHECK | W3 | 125 (95) |
| T3-IMPORT-COMMIT-STAGING | MUST | byte check, marker first, attempt directory, publish | LIVE-CHECK | W3 | 150 (119) |
| T3-IMPORT-COMMIT-RECOVERY | MUST | discard; marker recovery by receipt | DRAFT-TX, STAGING | W4 | 145 (115) |
| T3-IMPORT-COMMIT-HISTORY | MUST | test-only: editable draft, ordinary finalize, links unchanged | DRAFT-TX | W4 | 80 (61) |
| T3-IMPORT-COMMIT-ANDROID-ENCODER | MUST | Android encoder with JVM-tested bitmap steps | STAGING | W4 | 135 (105) |
| T3-IMPORT-COMMIT-COMMITTER | MUST | ordered commit, cleanup, idempotency, restart | RECOVERY | W5 | 180 (134) |
| T3-IMPORT-COMMIT-LOCK | MUST | exclusive lock for commit and recovery | COMMITTER | W6 | 178 (142) |
| T3-IMPORT-COMMIT-ANDROID-WIRING | MUST | no-follow publisher, committer factory | LOCK, ANDROID-ENCODER, HISTORY, T2-MEDIA-STORE-SURFACE | W7 | 133 (106) |
| T3-IMPORT-PANORAMA-EXIF-TIME | MUST | a photo on a `ROOM_PANORAMA` item is the room photo (issue #757); an EXIF time of 0 or less is no capture time (issue #759) | - | before T3-REPORT-IMPORT-UI | 120 (58) |

The depends_on column drops the `T3-IMPORT-COMMIT-` prefix of this split's own cards.
Each budget counts production and test lines; the card's PR summary and evidence sections do not count.
The sketch count in brackets is `wc -l` of a complete counting sketch of the card's files, with its acceptance tests (2026-12-09); each budget is at least 1.25 times it.
T3-IMPORT-COMMIT-ANDROID-WIRING was measured again on 2026-12-12 on master 5924c798, after COMMITTER added the durable root and the re-staging copy was chosen; the sketch has 106 lines and the budget is 133.

Acceptance mapping from the old card (old item, atomic clause -> the one owning new card item; other items that cite the clause say "Supports"):
- A1 a zero-blocker review (READY with a current preview) -> T3-IMPORT-COMMIT-PLAN A2.
- A1 stages all media and a durable recovery marker -> T3-IMPORT-COMMIT-STAGING A1.
- A1 before one database transaction -> T3-IMPORT-COMMIT-COMMITTER A1.
- A1 one transaction creates a Routine DRAFT plus immutable provenance -> T3-IMPORT-COMMIT-DRAFT-TX A1.
- A1 a normal editable draft -> T3-IMPORT-COMMIT-HISTORY A1.
- A2 a failure before commit exposes no inspection -> T3-IMPORT-COMMIT-COMMITTER A2 (staging, before and inside the transaction). DRAFT-TX A2 supports it.
- A2 a process interruption before commit; recovery removes unpublished media -> T3-IMPORT-COMMIT-RECOVERY A1. LOCK A1 supports it.
- A2 a failure after commit preserves the complete draft and clears only its marker -> T3-IMPORT-COMMIT-RECOVERY A2.
- A3 source SHA idempotency prevents duplicate native drafts -> T3-IMPORT-COMMIT-COMMITTER A3. LIVE-CHECK A4 supports it.
- A3 a prior abandoned attempt with no committed receipt can restart -> T3-IMPORT-COMMIT-COMMITTER A4.
- A4 imported items use the current template -> T3-IMPORT-COMMIT-LIVE-CHECK A2.
- A4 imported items use the current room-instance identities -> T3-IMPORT-COMMIT-LIVE-CHECK A3. DRAFT-TX A1 supports it.
- A4 only photos with an explicit reviewed privacy classification can reach commit -> T3-IMPORT-COMMIT-PLAN A1.
- A4 each photo retains its source digest -> T3-IMPORT-COMMIT-DRAFT-TX A1. STAGING A3 supports it.
- A4 missing native items remain unrated -> T3-IMPORT-COMMIT-DRAFT-TX A1. PLAN A4 supports it.
- A5 only ordinary completeness and finalize paths can place the record in history -> T3-IMPORT-COMMIT-HISTORY A1.
- A5 no existing finalized previous_inspection_id or baseline_inspection_id changes -> T3-IMPORT-COMMIT-HISTORY A2.
- Old dod_assert clauses map with the items above. Old hygiene (transaction, marker, idempotency and link-protection mutants) -> the hygiene lines of DRAFT-TX, STAGING, COMMITTER and HISTORY.
- The Android cards own no old clause; their items support A1 staging on a device. The device run itself is T3-REPORT-IMPORT-UI.

## Risks
- A reviewed note on an unrated target and a photo on an unrated target are refused at commit. The planner allows both at READY. T3-REPORT-IMPORT-UI must show the code; the owner may instead choose room-level photos or a required status.
- `scheduled_at` = report date at 12:00 Pacific/Auckland is a design choice. It sets `previous_inspection_id` resolution and enters the data hash at finalize.
- `AndroidBitmapOps` delegates each step to an existing Android helper in one line; no JVM test runs it. The device run is T3-REPORT-IMPORT-UI.
- The lock is a file lock: it serialises committers in one process and across processes, and a busy caller retries; it never waits.
- Two reviewed photos with the same bytes in one room break the unique index `idx_photo_active`. The transaction then fails whole and the committer removes the attempt. No silent drop.
- `PhotoImportPipeline.kt` is edited by T2-MEDIA-HASH-IDENTITY. No card here edits it; the Android encoder repeats its steps instead.
- Imported photos store `exif_time_ms` NULL: the report image bytes carry no trusted capture time.

## Proof
- Each card runs its declared DoD and records its specified RED evidence.
- Every DoD exited 1 on base because no test matched its filter (`No tests found for given includes`): eight on 8e08882b, LOCK and ANDROID-ENCODER on 5bd2b7f4 (2026-12-09).

## 10. After merge
ADR-0007, DATABASE-DESIGN, SECURITY and the TASK-BOARD rows follow at the closure of T3-IMPORT-COMMIT-ANDROID-WIRING.
