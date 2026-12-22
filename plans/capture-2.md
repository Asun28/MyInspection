---
slug: capture-2
title: Capture 2 (photo on every item, past reports, compare panes, drafts, defaults)
spec: docs/inspection-app-requirements.md
size: T2
status: draft
created: 2026-12-12T05:15:00Z
---

# Plan: Capture 2 (photo on every item, past reports, compare panes, drafts, defaults) (from docs/inspection-app-requirements.md)

## 1. Goal and boundaries
Goal: an inspector records one photo for each rated item with one tap, sees earlier photos beside the new one, and loses no work.
The plan builds on the existing `:core` library. It adds no account, no sync and no model in stage A.

Source 1, the owner's words in session on 2026-12-12, about prototype v2:
"feedback: 1. even it's good and will still need to take a picture 2. be able to view history reports 3. creat a comperasion mode with easy dongol 4. be able to compare the old history or historys images left or right/ top or bottom if the compare mode is enabled  3.save as a draft report, discaf the draft reports 5 have app seeting to be able to setup defatult seetings for each app functions to save extra time".

Source 2, the owner's reply in the same session (b47864d3, label aidlc-2d), 2026-12-12 at about 05:00Z.
The session had shown prototype v3 and three solutions: A (capture on the existing core, compare by item identity, no model), B (A plus photo alignment), C (B plus automatic change marking).
It had listed four recommendations and asked two things: "Reply `go A` to accept solution A with the four recommendations above, or name what to change." and "Is the look itself approved?".
The four recommendations were: every-item photos as the default with "issues only" as a setting; an in-app dated list of past reports; manual compare panes with automatic comparison kept out; the capture card unblocked from the export cards.
The owner answered "yes please" and "A B C".
The session reads the reply as accepting the four recommendations and requesting A, B and C. U1 to U7 record that working interpretation.
The stage order and gates, the limit of one or two earlier inspections, the discard confirmation and undo, and the five named settings groups are proposed design details. The owner did not confirm them one by one. Prototype v3 shows each of them, and the session's message before the reply described them.

Working interpretation and proposed details of 2026-12-12:

| # | Working interpretation, from the owner's words | Proposed detail, not separately confirmed | Earlier text that it changes |
|---|---|---|---|
| U1 | Every recorded, applicable item needs a photo, also when it is rated good. This is the default; a setting restores the adverse-only rule. | - | `docs/inspection-app-requirements.md` section 5, photo rules: only adverse findings force a photo |
| U2 | The app lists the finalized inspections of a property by date. | A past report opens as `context/DESIGN.md` states for a finalized inspection; no in-app report viewer is added. | Section 6 excludes a read-only history viewer; no card owns a dated list |
| U3 | A compare mode has one switch. It shows the earlier photos of the same item beside the new photo, left/right or top/bottom. | One or two earlier inspections. | Section 6 narrows compare to "see earlier visits while shooting"; side by side is a fallback only |
| U4 | A, B and C are all wanted. | The order A, B, C, and an entry gate before B and before C. | Section 6 excludes automatic photo comparison |
| U5 | The capture screens do not wait for the export cards. | - | `T2-CAPTURE-UI` depends on `T1-SHARE-SCREEN-PRIVACY`, which depends on `T3-REPORT-EXPORT-CORE` |
| U6 | An inspection can be saved as a draft, and a draft can be discarded. | Leaving keeps the draft. Discard asks first and can be undone. | Section 5 has draft autosave; nothing discards a draft |
| U7 | Settings hold defaults for the app functions. | Five groups: Inspection, Capture, Compare, Notice, Report. | Only the photo quality has a stored default |

Prototype v3 shows U1 to U7. It is `_local/prototype/myinspection-v1-prototype.html` on the owner's machine, with screenshots in `_local/prototype/shots/v3/`; both are gitignored.
The evidence for the interpretation and for the solutions is `_local/deep-review/2026-12-12.md` on the owner's machine.

In scope, registered with this plan: wave 1 of stage A, the first four cards of section 7, all merged; wave 2a, the five page-contract cards of section 7, registered by the revision of 2026-12-13, all merged; and wave 3, the fourteen core cards of section 7, registered by the revision of 2026-12-14.

Wave 3 supplies the core operations that the page contracts name. No UI card is registered before the wave 3 card that supplies its operation.
- Capture: durable attachment of an item photo before a rating exists, by inspection, room instance and stable item ID, with no invented rating and no change into room evidence. One command that attaches a photo and, in a photo run with `Rate OK on photo` on, rates an unrated item in the same transaction. One command that replaces a photo and keeps the old photo until the new one is saved. The run-item query. Where the photo policy of an inspection is stored, and its use by finalize. A change that these need in a frozen contract receives its version review first.
- Compare, as a rewrite of `T3-HISTORY-COMPARE`: the earlier inspections of the current inspection, the relation of each to it, the pair of a room by room key and instance number, the pair of an item also by stable ID, the one photo of each pane, and the outcome of each pane.
- Draft discard and restore in `:core`, serialized with draft creation, so a property never holds two drafts: soft delete, the baseline pointer of an Ingoing draft, photo files kept through the Undo window, then cleanup. The authoritative counts of ratings, photos and notes for the discard confirmation.
- A typed defaults store with the seven settings of the Defaults registry.

Cut:
- An in-app report viewer and a difference PDF.
- Automatic comparison of any kind in stage A.
- Accounts, sync and team features.
- The look tokens. `plans/field-ledger-look-2.md` owns them.
- `T2-CAPTURE-UI` and `T3-HISTORY-COMPARE` in wave 1. A revision of this plan rewrites them.

Deferred to revisions of this plan (no card is registered for these now):
- Wave 2b, after wave 3 has merged: the rewrite of `T2-CAPTURE-UI` as cards of at most 150 changed lines, without `T1-SHARE-SCREEN-PRIVACY` as a dependency (U5). Each UI card depends on the wave 3 card that supplies its core operation. The service operations follow `plans/app-boundary-assembly.md`.
- Wave 4: one database connection shared with the cleanup worker. Storage paths through `AppStoragePolicy`. A preview file written at ingest. A forced-kill test matrix and a timing harness.
- Stage B, photo alignment. Entry gate: the compare panes have merged, and the owner has supplied a fixed set of real old and new photo pairs from two inspections of one property. The revision that registers stage B sets the size of the set and the pass thresholds before the trial runs. The owner rules on the trial report.
- Stage C, automatic change marking. Entry gate: stage B has merged and its trial has passed, and the owner has labelled the same pairs as changed or unchanged. The revision sets the pass thresholds before the trial runs. A mark is a suggestion that the inspector confirms; no mark enters a report without a tap.

Known evidence against stages B and C, read by a research run and not re-read by the session:
- Indoor matching accuracy is low for every matcher: ScanNet AUC at 5 degrees is 9.0 for ORB, 12.5 for SuperPoint and 16.7 for XFeat (https://arxiv.org/html/2404.19174v1).
- The best supervised change-detection model scores F1 77.6 on its own data and 8.0 on unseen data (https://arxiv.org/html/2409.06214v4).

Targets, proposed in the deep review. A later wave turns each into an acceptance item:
- 1 tap for a good item in the photo run.
- 1 s or less from the shutter to the next item on a mid-range phone.
- 0 items lost in 200 forced kills across the capture steps.
- A crash rate below 1.09% and an ANR rate below 0.47%, the Android vitals limits.

Wave 1 success: the four cards merge. The requirements file states U1 to U7. `:core` reports photo gaps under both photo policies, lists the finalized inspections of a property, and forces a staged photo file before it verifies it.
Wave 2a succeeds when its five cards merge and `context/DESIGN.md` states the page contracts of U1, U2, U3, U6 and U7.
Wave 3 succeeds when its fourteen cards merge. `:core` then supplies each operation that the five page-contract cards name, and changes no screen.
Waves 1, 2a and 3 change no screen. The new capture flow is not usable before wave 3 and wave 2b have merged.
U2 is delivered only when a `Past inspections` row opens working report actions. `T3-REPORT-EXPORT-UI` owns those actions, and the revision that registers wave 2b names the dependency.

## 2. Minimal acceptable loop
T2-CAP2-RULINGS and T2-CAP2-PHOTO-POLICY together put the every-item photo rule in the requirements file and in the completeness function of `:core`.

## 3. Tech stack
none this version

## 4. Directory structure
One new package: `android/core/src/main/kotlin/nz/myinspection/core/history/`, with its test package.

## 4.5 Module design
- `docs/inspection-app-requirements.md` is the product boundary. Section 5 holds the photo rules and the draft rules. Section 6 holds the history scope. Section 12 lists what is confirmed.
- `docs/UI-UX-ELEMENTS.md` section 7 lists the excluded elements. It asks for a boundary update before a new element.
- `:core` `capture/Completeness.kt` holds the pure completeness functions. `computeMissingPhotos` has two callers: `InspectionRepository.missingPhotos` and `finalize/CompletenessPort.kt`.
- `:core` `media/StreamFileStager.kt` writes one producer pass into a temporary file, closes it, reads it back and verifies it. Its callers are `VerifiedAssetWorkflow` (camera and photo import) and `ImportMediaStaging` (report import).
- `:core` `db/Inspection.sq` holds the inspection table and its queries. Since wave 1 it provides `selectFinalizedByProperty`.
- `:app` `media/MediaFileStore.kt` publishes a staged file with `Files.move` and forces no directory. T2-CAP2-PUBLISH-SYNC (issue #704) adds a sync of the photo directory at each publish site, after the move and before the photo row.
- `context/DESIGN.md` is the page and component contract. On d61fc9bb no existing automated check reads it. Wave 2a adds document-contract DoDs: each page-contract card holds its exact replacement text, and its DoD finds the new rule texts and the removed texts, compares one main section with its registered text by SHA-256, and finds each dated owner-confirmation statement of the requirements file once, in its section, outside an HTML comment, with one answer date.
- Wave 1 adds no caller in `:app`. Wave 2b connects the report list. The existing staging callers inherit the force. The new photo policy stays unused until wave 3 connects storage, capture completeness and finalize.
- Wave 3 places each operation beside the code it extends. `capture/` gains the stored policy and the run items. `media/` gains the item target and the retake. `history/` gains compare. `application/` gains the run save and draft discard. A new package `defaults/` holds the typed defaults.
- Wave 3 adds no caller in `:app`. Wave 2b connects each operation, holds one `DraftDiscard` for the process, routes every draft creation through `DraftDiscard.create`, report import included, and stores the defaults in its preferences.

## 5. Data model and state machine
No schema change and no migration in wave 1. `Inspection.sq` gains one named query, `selectFinalizedByProperty`, under a query-only freeze exception for T2-CAP2-REPORT-LIST.
The owner granted the exception in orchestrator session aidlc-7a on 2026-12-12 (UTC), with the answer "Grant query-only (Recommended)". The card is the version review. Its run removes the FrozenPaths entry `android/core/src/main/sqldelight/` and restores it unchanged before merge. Its DoD adds the migration verification and the schema snapshot gate.
The photo policy is an argument in wave 1. Wave 3 stores it, subject to owner question 3 below.

Wave 3 adds schema v7 under the version review of T2-CAP2-SCHEMA-V7. It is expand only, and every v6 row keeps its meaning:
- `photo.item_stable_id TEXT` names the item of an item photo, also before the item has a rating. A v6 photo keeps NULL.
- `inspection_photo_policy (inspection_id PRIMARY KEY, photo_policy, created_at)` holds one row per inspection created on v7, with a CHECK for the two policy names. No query updates or deletes it. A v6 inspection has no row and reads `ADVERSE_ONLY`.
- A photo is a room photo when `inspection_item_id` and `item_stable_id` are both NULL. The first rating of an item links its pending photos.

Two query-only version reviews follow: `insertItemPhoto` and `linkPendingItemPhotos` in `Photo.sq` (T2-CAP2-ITEM-PHOTO-SQL); `discardDraft`, `restoreDiscardedDraft` and `selectDiscardedDrafts` in `Inspection.sq` and `clearDiscardedBaseline` in `Tenancy.sq` (T2-CAP2-DRAFT-DISCARD-SQL).
Each frozen card runs steps 1 to 5 of T2-CAP2-REPORT-LIST with the step-3 script of T2-CAP2-SCHEMA-V7, its own prompt and the git blob of each target before and after step 3. Its DoD adds the migration verification, check-secrets and the `scripts/_config.ps1` baseline.
A trial in a clone at 47731434 ran step 3 of the three cards in order. Each `claude -p` session wrote every target as its expected blob, and the script restored the baseline.
A third query-only version review adds `hasActiveReferenceToRelPath` to `Photo.sq` for issue #621 (T2-PHOTO-COMPENSATION-REFERENCES-SQL), by the same steps. T2-PHOTO-COMPENSATION-REFERENCES then reads it in the recorder compensation.
The owner delegated the exception choice to Codex's advice in the session of 2026-12-20, and Codex advised granting it query-only (advise-owner-4-1).
A fourth query-only version review adds `selectActiveByTemplateVersionAndStableId` to `CheckItemDef.sq` for issue #705 (T2-CAP2-ITEM-DEF-LOOKUP), by the same steps. The same card reads it in `setItemStatus`, `PhotoRunSave` and `ComparePanes`.
The owner recommended option A of the issue on 2026-12-22. The owner's ruling is recorded in the card before registration.

Draft discard state: an active DRAFT has `deleted_at` NULL. Discard sets `deleted_at` and opens a 5 s Undo window in memory. Restore inside the window clears `deleted_at`. The window ends after 5 s, at a later discard, when a new draft of its property is saved, or when the process ends. One window is open at a time: the `undo-snackbar` component commits the first action at the second. `DraftDiscard.create` refuses a second draft of a property. After the window ends, the cleanup soft-deletes the photos of the draft, and `OrphanedAssetCleanup` removes their files.

## 6. Contracts and core interfaces
Photo policy, in `capture/Completeness.kt`:

```kotlin
enum class ItemPhotoPolicy { ADVERSE_ONLY, EVERY_RATED_ITEM }

fun computeMissingPhotos(
    type: String,
    rooms: List<RoomSnapshot>,
    policy: ItemPhotoPolicy = ItemPhotoPolicy.ADVERSE_ONLY,
): PhotoCompleteness
```

Item gap rule. An item that is not recorded never has a gap.

| Policy | Photo rule of the item | Recorded status | Item photos | Gap |
|---|---|---|---|---|
| `ADVERSE_ONLY` | `ADVERSE_ONLY` | adverse for the type | 0 | yes |
| `ADVERSE_ONLY` | any other case | | | no |
| `EVERY_RATED_ITEM` | `ADVERSE_ONLY` or none | not `NOT_APPLICABLE` | 0 | yes |
| `EVERY_RATED_ITEM` | `ROOM_PANORAMA` | any | any | no |
| `EVERY_RATED_ITEM` | any | `NOT_APPLICABLE` | any | no |
| `EVERY_RATED_ITEM` | any | any | 1 or more | no |

The `EVERY_RATED_ITEM` rule does not read the inspection type: `NOT_APPLICABLE` is the not-applicable status of both status domains of `TemplateDomains`.
The photo of a `ROOM_PANORAMA` item is the room photo. The room rule is the same under both policies: a room with a `ROOM_PANORAMA` item and no room photo has a room gap.
Template `routine-v2` defines 92 items across 8 room types: 81 with `ADVERSE_ONLY`, 8 with `ROOM_PANORAMA` and 3 with no rule. With one instance of each room, no suppressed item and every item applicable, `EVERY_RATED_ITEM` requires 84 item photos and 8 room photos for completeness. `BEDROOM` is repeatable: each extra bedroom adds 8 item photos and 1 room photo. Extra photos stay allowed.

Staging, in `media/StreamFileStager.kt`: `stageWith` gains the seam `force: (File) -> Unit`. Its default opens the temporary file for writing and calls `FileChannel.force(true)`. The order is: producer pass, close, force, verification read. The interface `VerifiedAssetStager` does not change.

Past inspections, in `history/PastInspections.kt`:

```kotlin
data class PastInspection(val inspectionId: String, val type: String, val scheduledAt: Long, val finalizedAt: Long)

class PastInspections(private val db: MyInspectionDatabase) {
    fun finalizedFor(propertyId: String): List<PastInspection>
}
```

The new query `selectFinalizedByProperty` of `Inspection.sq` selects the rows with the given `property_id`, `status = 'FINALIZED'` and `deleted_at IS NULL`, ordered by `scheduled_at DESC, id DESC`.

Wave 3 operations, one line each; each card holds the exact signature:
- `InspectionRepository.createInspection(..., photoPolicy = ADVERSE_ONLY)` stores the policy; `storedPhotoPolicy(db, id)` reads it for capture and finalize.
- `PhotoTarget.itemStableId` saves an item photo before a rating; `setItemStatus` links it when it creates the item row.
- `InspectionRepository.photoRunItems(inspectionId, roomInstanceId): List<PhotoRunItem>`, in template order, empty under `ADVERSE_ONLY`.
- `PhotoRunSave.save(..., rateOk, record)` attaches the photo and rates an unrated item `GOOD` (`NO_ISSUE` for `ANNUAL`) in one transaction.
- `PhotoReplacer.replace(oldPhotoId, ...)` records the new photo on the old target, then removes the old photo, in one transaction.
- `EarlierInspections.of(inspectionId)` lists finalized inspections of the property scheduled strictly before, newest first, each `PREVIOUS`, `BASELINE` or `NONE`.
- `ComparePanes.pane(roomInstanceId, stableId?, earlierInspectionId)` returns `READY`, `NO_MATCH`, `NO_PHOTO`, `ARCHIVED` or `FAILED`, with the one photo of the pane. An item pane takes the photos of its stable id or its item row, so an earlier photo saved before its rating counts.
- `DraftDiscard.discard`, `restore`, `create(propertyId) { ... }` and `removeEndedDiscardPhotos`, under one lock of the one instance of the process; `create` returns null while the property holds a draft; `draftCounts(db, id)` for the dialog.
- `CaptureDefaults`, `CaptureDefaultsCodec` and `readCaptureDefaults`, with the seven first values of the Defaults registry.

## Files that change
- plans/capture-2.md (new)
- specs/tasks/T2-CAP2-RULINGS.md (new)
- specs/tasks/T2-CAP2-PHOTO-POLICY.md (new)
- specs/tasks/T2-CAP2-STAGE-FORCE.md (new)
- specs/tasks/T2-CAP2-REPORT-LIST.md (new)
- docs/inspection-app-requirements.md
- docs/UI-UX-ELEMENTS.md
- android/core/src/main/kotlin/nz/myinspection/core/capture/Completeness.kt
- android/core/src/test/kotlin/nz/myinspection/core/capture/ItemPhotoPolicyTest.kt (new)
- android/core/src/main/kotlin/nz/myinspection/core/media/StreamFileStager.kt
- android/core/src/test/kotlin/nz/myinspection/core/media/StreamFileStagerForceTest.kt (new)
- android/core/src/main/sqldelight/nz/myinspection/core/db/Inspection.sq
- android/core/src/main/kotlin/nz/myinspection/core/history/PastInspections.kt (new)
- android/core/src/test/kotlin/nz/myinspection/core/history/PastInspectionsTest.kt (new)
- specs/tasks/T2-CAP2-PAGE-ITEM-PHOTO.md (new)
- specs/tasks/T2-CAP2-PAGE-PHOTO-RUN.md (new)
- specs/tasks/T2-CAP2-PAGE-COMPARE.md (new)
- specs/tasks/T2-CAP2-PAGE-DRAFT.md (new)
- specs/tasks/T2-CAP2-PAGE-DEFAULTS.md (new)
- specs/tasks/T2-CAP2-PAGE-RUN-STATUS.md, T2-CAP2-PAGE-RUN-FLOW.md (new, issue #709)
- context/DESIGN.md
- specs/tasks/T2-CAP2-SCHEMA-V7.md, T2-CAP2-POLICY-STORE.md, T2-CAP2-ITEM-PHOTO-SQL.md, T2-CAP2-ITEM-PHOTO.md, T2-CAP2-RUN-ITEMS.md, T2-CAP2-RUN-SAVE.md, T2-CAP2-PHOTO-REPLACE.md (new, wave 3)
- specs/tasks/T2-CAP2-COMPARE-EARLIER.md, T2-CAP2-COMPARE-PANES.md, T2-CAP2-DRAFT-DISCARD-SQL.md, T2-CAP2-DRAFT-DISCARD.md, T2-CAP2-DRAFT-CREATE.md, T2-CAP2-DRAFT-CLEANUP.md, T2-CAP2-DEFAULTS-STORE.md (new, wave 3)
- android/core/src/main/sqldelight/nz/myinspection/core/db/6.sqm (new), InspectionPhotoPolicy.sq (new), Photo.sq, Inspection.sq, Tenancy.sq
- android/core/src/main/sqldelight/databases/6.db (new), configs/secrets/tracked-sensitive-allowlist.json
- android/core/src/main/kotlin/nz/myinspection/core/capture/InspectionRepository.kt, PhotoPolicyStore.kt (new), PhotoRun.kt (new)
- android/core/src/main/kotlin/nz/myinspection/core/media/PhotoAssociation.kt, PhotoReplace.kt (new)
- android/core/src/main/kotlin/nz/myinspection/core/finalize/CompletenessPort.kt, InspectionSnapshotAssembler.kt
- android/core/src/main/kotlin/nz/myinspection/core/model/InspectionSnapshot.kt (one KDoc line)
- android/core/src/main/kotlin/nz/myinspection/core/history/EarlierInspections.kt (new), ComparePanes.kt (new)
- android/core/src/main/kotlin/nz/myinspection/core/application/PhotoRunSave.kt (new), DraftDiscard.kt (new), DraftCleanup.kt (new), DraftRecheck.kt
- android/core/src/main/kotlin/nz/myinspection/core/defaults/CaptureDefaults.kt (new)
- one new test class per card under android/core/src/test/kotlin/nz/myinspection/core/, and the three schema version pins
- docs/DATABASE-DESIGN.md

## Order of work
The numbered order is a suggested schedule; depends_on in section 7 is binding.
1. The registration commit adds this plan and the four cards. It changes no existing card.
2. The four cards run in any order. No two of them change the same file.
3. The revision of 2026-12-13 registers wave 2a, the five page-contract cards. They run in the serial order of section 7, because each changes `context/DESIGN.md`. Each asks the owner its own questions before it edits a line.
4. Wave 3 follows wave 2a, wave 2b follows wave 3, and wave 4 follows wave 2b. Each is a revision of this plan, registered after the wave before it has merged.
5. The revision of 2026-12-14 registers wave 3, the fourteen core cards. The three frozen cards run one at a time, each after its owner ruling: T2-CAP2-SCHEMA-V7, then T2-CAP2-ITEM-PHOTO-SQL, then T2-CAP2-DRAFT-DISCARD-SQL. The other cards follow depends_on.
6. Stage B and stage C follow, each after its entry gate.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Budget (sketch) |
|---|---|---|---|---|---|
| T2-CAP2-RULINGS | MUST | The requirements file and the exclusion list state U1 to U7 | - | W1 | 45 (31) |
| T2-CAP2-PHOTO-POLICY | MUST | `ItemPhotoPolicy`; `computeMissingPhotos` reports each rated item without a photo under `EVERY_RATED_ITEM` | - | W1 | 140 (112) |
| T2-CAP2-STAGE-FORCE | MUST | `StreamFileStager` forces a staged file before it verifies it | - | W1 | 120 (95) |
| T2-CAP2-REPORT-LIST | MUST | `PastInspections.finalizedFor` and the query `selectFinalizedByProperty` | - | W1 | 150 (118) |
| T2-CAP2-PAGE-ITEM-PHOTO | MUST | `context/DESIGN.md` shows a compact photo tile on every item card; the photo policy decides the requirement | T2-CAP2-RULINGS | W2a, serial | 50 (37) |
| T2-CAP2-PAGE-PHOTO-RUN | MUST | The camera saves on one tap; the last-shot panel, the photo run, Retake, exit and restore rules; no review step | T2-CAP2-PAGE-ITEM-PHOTO | W2a, serial | 95 (73) |
| T2-CAP2-PAGE-COMPARE | MUST | Compare mode: one toggle, date chips, layout choice, `compare-panes`, pairing by core, overlay rule | T2-CAP2-PAGE-PHOTO-RUN | W2a, serial | 80 (62) |
| T2-CAP2-PAGE-DRAFT | MUST | `Past inspections` on the property hub; `Discard draft` with confirmation and Undo | T2-CAP2-PAGE-COMPARE | W2a, serial | 45 (35) |
| T2-CAP2-PAGE-DEFAULTS | MUST | The page `DEFAULTS_SETTINGS` with seven settings in five groups and their read moments | T2-CAP2-PAGE-DRAFT | W2a, serial | 40 (31) |
| T2-CAP2-PAGE-RUN-STATUS | MUST | `context/DESIGN.md` and section 6 (issue #709): adverse statuses on the last-shot panel, the run action in the dock, `Photo for` at setup, a 6 s Undo window | - | before the #706 cards, serial | 120 (69) |
| T2-CAP2-PAGE-RUN-FLOW | MUST | `context/DESIGN.md` and section 6 (issue #709): `Skip` in a photo run, a run start on the room photo panel, a `144dp` minimum for compare panes | T2-CAP2-PAGE-RUN-STATUS | before the #706 cards, serial | 120 (30) |
| T2-CAP2-SCHEMA-V7 | MUST | Schema v7: `photo.item_stable_id` and `inspection_photo_policy`, migration, snapshot `6.db` | - | W3a, frozen | 145 (116) |
| T2-CAP2-COMPARE-EARLIER | MUST | `EarlierInspections.of`: finalized, same property, strictly before, with the relation | - | W3a | 123 (99) |
| T2-CAP2-DEFAULTS-STORE | MUST | `CaptureDefaults`: the seven settings, their first values and a strict codec | - | W3a | 133 (107) |
| T2-CAP2-POLICY-STORE | MUST | `createInspection` stores the policy; capture and finalize read it | T2-CAP2-SCHEMA-V7 | W3b | 115 (92) |
| T2-CAP2-ITEM-PHOTO-SQL | MUST | `insertItemPhoto` and `linkPendingItemPhotos` in `Photo.sq` | T2-CAP2-SCHEMA-V7 | W3b, frozen | 150 (124) |
| T2-CAP2-COMPARE-PANES | MUST | `ComparePanes.pane`: pairing, an earlier pending photo, and the five outcomes | T2-CAP2-SCHEMA-V7 | W3b | 150 (127) |
| T2-CAP2-ITEM-PHOTO | MUST | An item photo before its rating, linked at the first rating, never a room photo | T2-CAP2-ITEM-PHOTO-SQL, T2-CAP2-POLICY-STORE | W3c | 136 (109) |
| T2-CAP2-DRAFT-DISCARD-SQL | MUST | `discardDraft`, `restoreDiscardedDraft`, `selectDiscardedDrafts`, `clearDiscardedBaseline` | T2-CAP2-ITEM-PHOTO-SQL | W3c, frozen | 127 (102) |
| T2-CAP2-RUN-ITEMS | MUST | `photoRunItems`: the run items of a room in template order | T2-CAP2-ITEM-PHOTO | W3d | 113 (91) |
| T2-CAP2-RUN-SAVE | MUST | `PhotoRunSave.save`: attach plus rate OK in one transaction | T2-CAP2-ITEM-PHOTO | W3d | 148 (119) |
| T2-CAP2-PHOTO-REPLACE | MUST | `PhotoReplacer.replace`: retake on the same target, old photo removed | T2-CAP2-ITEM-PHOTO | W3d | 150 (126) |
| T2-CAP2-DRAFT-DISCARD | MUST | `DraftDiscard`: discard, restore, the 5 s window, one window at a time | T2-CAP2-DRAFT-DISCARD-SQL | W3d | 150 (124) |
| T2-CAP2-DRAFT-CREATE | MUST | `DraftDiscard.create`: one draft per property, and a new draft of the property ends its window | T2-CAP2-DRAFT-DISCARD | W3e | 107 (86) |
| T2-CAP2-DRAFT-CLEANUP | MUST | `draftCounts` and the photo cleanup after the window | T2-CAP2-DRAFT-CREATE | W3f | 150 (120) |

Each budget counts production, test and document lines; the card file does not count.
The sketch count in brackets is the changed lines (added plus deleted) of a complete sketch of the card (2026-12-12). The base is 45134bdf for the three code cards and 48b4bee8 for T2-CAP2-RULINGS. Each budget is at least 1.25 times the count.
For the five page-contract cards the sketch date is 2026-12-13 and the base is d61fc9bb. Each sketch applies the cards before it.
No existing card gains a dependency. T2-CAP2-PAGE-ITEM-PHOTO depends on T2-CAP2-RULINGS, and each later page-contract card depends on the one before it.
For the fourteen wave 3 cards the prototype date is 2026-12-14 and the base is 47731434. The prototypes were stacked in depends_on order: SCHEMA-V7, POLICY-STORE, ITEM-PHOTO-SQL, ITEM-PHOTO, RUN-ITEMS, RUN-SAVE, PHOTO-REPLACE, COMPARE-EARLIER, COMPARE-PANES, DRAFT-DISCARD-SQL, DRAFT-DISCARD, DRAFT-CREATE, DRAFT-CLEANUP, DEFAULTS-STORE. The count in brackets is the changed lines of the prototype. Each budget is 1.25 times the count, rounded down, and at most 150.
Cards that change the same file are serialized through depends_on. The three frozen cards also change `scripts/_config.ps1` inside step 3, so each waits for the one before it.

### Wave 3 owner questions
Each frozen card stops before step 3 until the owner answers question 1. The other questions have a recommendation that the cards implement; the owner confirms it or amends the cards before a run starts.
1. Version reviews: grant schema v7 (T2-CAP2-SCHEMA-V7) and the two query-only reviews (T2-CAP2-ITEM-PHOTO-SQL, T2-CAP2-DRAFT-DISCARD-SQL), each run through steps 1 to 5 of T2-CAP2-REPORT-LIST with the step-3 script of T2-CAP2-SCHEMA-V7 and its own prompt. Recommendation: grant all three.
2. An item photo before its rating: `photo.item_stable_id`, linked at the first rating (recommended); or a nullable `inspection_item.status`, which rebuilds the table and changes every reader of a status; or a separate pending table.
3. Where the photo policy lives: a separate table with a CHECK and no update query (recommended); or a rebuilt `inspection` table with a CHECK column; or a column with no CHECK that Kotlin decodes and fails closed on.
4. Compare: the pane shows the first photo of its target by creation time (recommended), or the newest. An inspection that is both previous and baseline reads `BASELINE` (recommended), or `PREVIOUS`.
5. Draft discard: a discarded Ingoing draft stops being its tenancy baseline, and restore sets it again (recommended). After the window the cleanup soft-deletes the photos of the draft, and `OrphanedAssetCleanup` removes the files (recommended); the draft row stays soft-deleted. One Undo window is open at a time, so a second discard inside 5 s ends the first (recommended, the `undo-snackbar` rule of `context/DESIGN.md`); or each property keeps its own window, which the one snackbar cannot offer.

Owner answers of 2026-12-14, in orchestrator session 462b5ede, given as AskUserQuestion answers:
1. "Grant all three (Recommended)": the three version reviews are granted. Each frozen card records the ruling in its section Frozen-path version review.
2. "item_stable_id link (Recommended)".
3. "Own table + CHECK (Recommended)".
4. and 5. "Accept both (Recommended)": the compare and draft-discard recommendations, as the cards implement them.

Open items that the cards record and leave to a later card:
6. A pending photo whose item has no rating at finalize stays pending, for example when the item is suppressed after the photo. The snapshot lists it with `isRoomLevel` false and no item row. Compare shows it on the pane of its item, by stable id (T2-CAP2-COMPARE-PANES). `ReportContentProjector` admits it neither as a room photo nor as an item photo, so the card that builds a report from database rows decides its place in a report.
7. `T3-HISTORY-COMPARE` keeps status todo. The registration commit leaves it unchanged; the revision that registers wave 2b supersedes its core part with T2-CAP2-COMPARE-EARLIER and T2-CAP2-COMPARE-PANES.
8. `DraftDiscard.create` refuses a second draft of a property (T2-CAP2-DRAFT-CREATE). `createInspection` itself does not, so wave 2b routes every draft creation through `create`, with `ImportDraftWriter` and `ImportCommitter` of report import.
9. The draft row of a discarded draft stays in the database. A purge of old discarded drafts belongs to a retention card.

## Risks
- The session reads "yes please" and "A B C" as stated in section 1. If the owner meant otherwise, the owner amends the cards before a run starts. Each page-contract card of wave 2a asks the owner its own questions and stops without the owner's words. T2-CAP2-PAGE-COMPARE, T2-CAP2-PAGE-DRAFT and T2-CAP2-PAGE-DEFAULTS then mark their proposed details of section 1 as confirmed in the requirements file. The stage order A, B, C and its gates stay a proposed detail.
- U1 increases the required photo evidence. The count depends on the repeatable room instances and on the applicable items, and 92 is not an upper bound. Capture time and storage rise with it. The setting of U1 restores the earlier rule, and wave 4 measures the time.
- T2-CAP2-RULINGS and T2-LOOK2-TYPE-DOC change different lines of `docs/UI-UX-ELEMENTS.md`. The card that merges second takes master first.
- `EVERY_RATED_ITEM` has no caller until T2-CAP2-POLICY-STORE stores the policy and finalize reads it. Until wave 2b passes the default, every caller keeps `ADVERSE_ONLY`, and the requirements file is ahead of the app.
- Between wave 1 and wave 2a, `context/DESIGN.md` still states the adverse-only photo marks and the split screen as a fallback. The page-contract cards of wave 2a remove the difference.
- After wave 2a, `context/DESIGN.md` names core operations that do not exist: an item photo attached before a rating exists, the save command of the photo run, the replace command, the run-item query, the compare queries, draft discard and restore, and the defaults store. Until wave 3 supplies them, the page contracts are ahead of `:core`.
- Schema v7 is a version change of a frozen contract. A wrong migration damages stored inspections. The migration test copies the v6 snapshot with a photo row, and `verifyMainMyInspectionDatabaseMigration` compares the migrated and the fresh schema.
- Three readers change the room-photo rule. A v6 photo has `item_stable_id` NULL, so no stored result and no `data_hash` changes. Only rows that wave 3 writes reach the new branch.
- The Undo window lives in memory. A process death inside 5 s ends it, as the page contract states, and the draft stays discarded. A second discard inside 5 s ends the first window in the same way.
- Each frozen card starts a headless `claude -p` in step 3. The step-3 script of T2-CAP2-SCHEMA-V7 keeps the restore of T2-CAP2-REPORT-LIST on every exit path, and each DoD checks the baseline. A target with another blob at the start stops the run.
- The page contracts differ from prototype v3 in named points: no Reports tab, seven default settings where the prototype shows twelve, an Undo window of 5 s where it shows 6 s, and the status buttons `OK` and `Needs attention`. A filled photo tile opens the preview where the prototype retakes. The shutter rates an item only in a photo run. Compare is offered for an Ingoing inspection when core lists an earlier inspection. Each card asks the owner about its own points.
- The five page-contract cards change `context/DESIGN.md` one after the other. A card of another plan that changes the same lines merges first or waits; `T4-DESIGN-PAIR-USAGE-DUTIES` is the one open card that lists the file.
- The force adds one synchronous device write for each staged photo. It runs on the caller's thread. Wave 2b must place ingest off the main thread, and wave 4 measures the shutter-to-next time against the 1 s target.
- A force of the file content does not make the later rename durable. Until T2-CAP2-PUBLISH-SYNC (issue #704) merges, no directory sync follows publication before the photo row commits.
- That card orders each photo row after the directory sync returns. What the sync guarantees after a power cut depends on the device storage (owner comment on #704).
- T2-CAP2-PUBLISH-SYNC adds one directory sync for each new photo on the ingest thread. T2-CAP2-PUBLISH-SYNC-TIMING, registered with the wave 2b card that connects the photo-run shutter to `CameraPhotoIngestPipeline.ingest`, has the owner measure the shutter-to-next time with and without that sync on the owner's test phone.
- Stage C may fail its gate. The published accuracy on unseen rooms is low. The plan then ends at stage B, on the owner's ruling.
- A cold Gradle run in a new checkout took 540 s and 623 s on a loaded machine, and the loop stops a DoD at 540 s. A lane compiles the worktree once before it records a RED run.

## Proof
- Each card runs its declared DoD and records its RED evidence.
- Sketch trials of 2026-12-12 are recorded in section 7 and in each card's Size estimate. On base each DoD exits 1; on the sketch each exits 0.
- Master moved from 45134bdf to 48b4bee8 before registration. The move changes `context/DESIGN.md`, lines 17 and 18 of `docs/UI-UX-ELEMENTS.md` and one card file. It changes no line that a wave 1 card changes or cites.
- The T2-CAP2-RULINGS trial was repeated on the documents of 48b4bee8, with the same results.
- Prototype v3: a scripted click test passes 63 of 63 checks in light and dark, English and Chinese.
- Wave 2a trial of 2026-12-13 on d61fc9bb: for each of the five cards the DoD exits 1 on the documents before the card and 0 on the sketch. The 205 mutants that the cards list, one per copy, each gave its expected line, and an unchanged copy exits 0. The mutants prove the checks that they name. Requirement coverage and consistency are the subject of the Codex review rounds.
- The blocks of each card's Replacement text, read back from the card file, rebuild the sketch byte for byte. Each DoD also exits 0 on the documents after all five cards.
- Wave 3 prototype of 2026-12-14 on 47731434, in a scratch worktree, stacked in depends_on order: each DoD exits 1 with only the card's test added and 0 on the prototype, and each named mutant fails a named test or check. Codex review round 1 of 2026-12-14 agreed with 6 cards and named changes to 7 cards and this plan; round 2 agreed with all fourteen cards and this plan, with no required change. The record is `_local/wave3-2026-12-14/` on the owner's machine.
- A Codex design consult of 2026-12-12 on the wave 2a decisions agreed with 11, changed 12 and added 8. Codex review round 1 of 2026-12-13 named 17 changes, round 2 named 4, and rounds 3, 4 and 5 named 3 each. The cards and this revision carry all of them. The record is `_local/cap2-w2-consensus/` on the owner's machine.

## 10. After merge
none this version (development-only target)
