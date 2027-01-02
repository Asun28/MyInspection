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

In scope, registered with this plan: wave 1 of stage A, the first four cards of section 7, all merged; wave 2a, the five page-contract cards of section 7, registered by the revision of 2026-12-13, all merged; wave 3, the fourteen core cards of section 7, registered by the revision of 2026-12-14, all merged; and the wave 2b services, the eleven service cards of section 7, registered by the revision of 2026-12-22 (issue #703).

Wave 3 supplies the core operations that the page contracts name. No UI card is registered before the wave 3 card that supplies its operation.
- Capture: durable attachment of an item photo before a rating exists, by inspection, room instance and stable item ID, with no invented rating and no change into room evidence. One command that attaches a photo and, in a photo run with `Rate OK on photo` on, rates an unrated item in the same transaction. One command that replaces a photo and keeps the old photo until the new one is saved. The run-item query. Where the photo policy of an inspection is stored, and its use by finalize. A change that these need in a frozen contract receives its version review first.
- Compare, the core part of `T3-HISTORY-COMPARE`, which the revision that registers the wave 2b screens supersedes: the earlier inspections of the current inspection, the relation of each to it, the pair of a room by room key and instance number, the pair of an item also by stable ID, the one photo of each pane, and the outcome of each pane.
- Draft discard and restore in `:core`, serialized with draft creation, so a property never holds two drafts: soft delete, the baseline pointer of an Ingoing draft, photo files kept through the Undo window, then cleanup. The authoritative counts of ratings, photos and notes for the discard confirmation.
- A typed defaults store with the seven settings of the Defaults registry.

The wave 2b services give each operation that issue #703 names an entry point in `:app`. They change no screen. A screen card is the first caller of most of them; the photo cleanup worker calls `PhotoCleanup`, which runs the draft step first.
- Drafts: start a draft through `DraftDiscard.create` with the photo policy as a parameter, find the active draft of a property, discard, restore, and the counts of the dialog. The process holds one `DraftDiscard`.
- History, read only: the past inspections, the earlier inspections and the compare panes.
- Photo writes: the run items, the run save and the retake, each write through the gate.
- Defaults: `:app` stores the `CaptureDefaults` codec in its preferences.
- Cleanup: the photo cleanup worker runs `PhotoCleanup` of the process composition, so it gets no database and the process keeps one connection. `PhotoCleanup` soft-deletes the photos of a draft whose window has ended, before its orphan cleanup.

Cut:
- An in-app report viewer and a difference PDF.
- Automatic comparison of any kind in stage A.
- Accounts, sync and team features.
- The look tokens. `plans/field-ledger-look-2.md` owns them.
- `T2-CAPTURE-UI` and `T3-HISTORY-COMPARE` in waves 1 to 3 and in the wave 2b services. The wave 2b screen cards supersede them (section 7, T2-CAPTURE-UI and T3-HISTORY-COMPARE).

Deferred to revisions of this plan (no card is registered for these now):
- The wave 2b screens (issue #706): the screens of `T2-CAPTURE-UI` and `T3-HISTORY-COMPARE` as cards of at most 120 changed lines, without `T1-SHARE-SCREEN-PRIVACY` as a dependency (U5). Section 7 names the screen fixes, their order and their dependencies. Each screen card depends on the service card that supplies its operation. The service operations follow `plans/app-boundary-assembly.md`.
- Wave 4: storage paths through `AppStoragePolicy`. A preview file written at ingest. A forced-kill test matrix and a timing harness. T2-CAP2-SVC-CLEANUP-DB gives the cleanup worker the one database connection, so wave 4 no longer holds that item.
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
The wave 2b services succeed when their eleven cards merge. `:app` then has an entry point for each operation that issue #703 names: in `AppServices`, in `CaptureDefaultsStore`, or in the cleanup worker. No service of `AppServices` names a database, driver, file or path type. `PhotoCleanup` takes the media root of the worker. The photo ingest port (W1), the property service (W2) and the reads of the item screens (W9) stay open.
Waves 1, 2a and 3 and the wave 2b services change no screen. The new capture flow is not usable before the wave 2b screens have merged.
U2 is delivered only when a `Past inspections` row opens working report actions. `T3-REPORT-EXPORT-UI` owns those actions. Screen fix 5 of section 7 opens them only after `T3-REPORT-EXPORT-UI` has merged.

## 2. Minimal acceptable loop
T2-CAP2-RULINGS and T2-CAP2-PHOTO-POLICY together put the every-item photo rule in the requirements file and in the completeness function of `:core`.

## 3. Tech stack
none this version

## 4. Directory structure
New packages, each with its test package: `android/core/src/main/kotlin/nz/myinspection/core/history/`, `android/core/src/main/kotlin/nz/myinspection/core/defaults/` and `android/app/src/main/kotlin/nz/myinspection/app/feature/settings/defaults/`.

## 4.5 Module design
- `docs/inspection-app-requirements.md` is the product boundary. Section 5 holds the photo rules and the draft rules. Section 6 holds the history scope. Section 12 lists what is confirmed.
- `docs/UI-UX-ELEMENTS.md` section 7 lists the excluded elements. It asks for a boundary update before a new element.
- `:core` `capture/Completeness.kt` holds the pure completeness functions. `computeMissingPhotos` has two callers: `InspectionRepository.missingPhotos` and `finalize/CompletenessPort.kt`.
- `:core` `media/StreamFileStager.kt` writes one producer pass into a temporary file, closes it, reads it back and verifies it. Its callers are `VerifiedAssetWorkflow` (camera and photo import) and `ImportMediaStaging` (report import).
- `:core` `db/Inspection.sq` holds the inspection table and its queries. Since wave 1 it provides `selectFinalizedByProperty`.
- `:app` `media/MediaFileStore.kt` publishes a staged file with `Files.move` and forces no directory. T2-CAP2-PUBLISH-SYNC (issue #704) adds a sync of the photo directory at each publish site, after the move and before the photo row.
- `context/DESIGN.md` is the page and component contract. On d61fc9bb no existing automated check reads it. Wave 2a adds document-contract DoDs: each page-contract card holds its exact replacement text, and its DoD finds the new rule texts and the removed texts, compares one main section with its registered text by SHA-256, and finds each dated owner-confirmation statement of the requirements file once, in its section, outside an HTML comment, with one answer date.
- Wave 1 adds no caller in `:app`. The wave 2b service `History` gives the report list its entry point. The existing staging callers inherit the force. The new photo policy stays unused until wave 3 connects storage, capture completeness and finalize.
- Wave 3 places each operation beside the code it extends. `capture/` gains the stored policy and the run items. `media/` gains the item target and the retake. `history/` gains compare. `application/` gains the run save and draft discard. A new package `defaults/` holds the typed defaults.
- Wave 3 adds no caller in `:app`. The wave 2b services give the operations of issue #703 an entry point in `AppServices`, in `CaptureDefaultsStore` or in the cleanup worker. The assembly holds the one `DraftDiscard`, and `AppComposition.forProcess` keeps one assembly for the process. The cleanup worker runs `photoCleanup` of that composition, so the process keeps one database connection. `Drafts.start` routes the draft creation of the capture screens through `DraftDiscard.create`; report import stays open item 8. `:app` stores the defaults in its preferences.
- The wave 2b services follow `RoomSave.kt`: in `:core` `application/`, each group is an interface and an extension of `ApplicationAssembly` that builds its implementation, a class or a lambda, on the assembly. The groups are `Drafts.kt`, `History.kt`, `PhotoRun.kt`, `PhotoCleanup.kt` and `DiscardedDraftPhotos.kt`. `:app` `feature/settings/defaults/` holds `CaptureDefaultsStore`, as `feature/settings/media/` holds the photo quality store. `:app` `media/PhotoRuntimeStorage` builds the photo port of `History`, so only the media package references `MediaFileStore`.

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

Draft discard state: an active DRAFT has `deleted_at` NULL. Discard sets `deleted_at` and opens a 6 s Undo window in memory. Restore inside the window clears `deleted_at`. The window ends after 6 s, at a later discard, when a new draft of its property is saved, or when the process ends. One window is open at a time: the `undo-snackbar` component commits the first action at the second. `DraftDiscard.create` refuses a second draft of a property. After the window ends, the cleanup soft-deletes the photos of the draft, and `OrphanedAssetCleanup` removes each file that no active photo names.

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

Page contract of the photo run, setup and Undo, changed by issue #709 (owner decisions of 2026-12-22, recorded on the issue; T2-CAP2-PAGE-RUN-STATUS):
- The last-shot panel offers each adverse status that core allows for the item, in place of `Needs attention` (option A). One tap saves the status, and the photo run continues. Core gains no state.
- The status save is `RoomSaver.save` with one `ItemAnswer`. It writes the note of that answer, so the screen passes the stored note; a null note deletes it.
- The dock also offers `Photograph {N} items` while core lists run items for the room, so a run restarts without a scroll.
- The setup form shows `Photo for` as an editable value that starts on the default. The draft creation takes the chosen policy.
- The Undo window is 6 s. `DraftDiscard` and section 5 hold 6 s since T2-CAP2-UNDO-WINDOW-6S.
- `Skip` in a photo run moves to the next run item. It saves nothing, changes no rating, note or photo, and leaves the item a run item (T2-CAP2-PAGE-RUN-FLOW).
- Outside a run, while core lists run items for the room, the room photo panel offers `Photograph {N} items`, which starts the run in the same camera.
- No compare pane is narrower than `144dp`. Where `SIDE_BY_SIDE` would make one narrower, the panes render as `STACKED` and the stored choice stays.
- The screen cards of issue #706 are drafted after T2-CAP2-PAGE-RUN-STATUS and T2-CAP2-PAGE-RUN-FLOW have merged.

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

Wave 2b services, one line each; each card names its members, and the prototype holds the exact signatures. Each write of a `:core` group runs inside `gatedWrite`, so a retired assembly writes nothing. The orphan cleanup of `PhotoCleanup` writes no row. It reads the database and deletes files without the gate, as on master (W4). Its draft step soft-deletes photos inside `gatedWrite`. `CaptureDefaultsStore` writes the preferences of `:app` and has no gate. A read does not pass the gate, as no read of the existing commands does.
- `ApplicationAssembly.draftDiscard` (internal): the one `DraftDiscard` of the assembly, with its Undo window timed on `System.nanoTime`.
- `drafts().start(type, propertyId, tenancyId, templateVersionId, scheduledAt, photoPolicy)` returns `Started(inspectionId)`, `Exists` or `Unavailable`.
- `drafts().activeDraft(propertyId)`, `discard(inspectionId)` with `Discarded(token)`, `NotDraft` or `Unavailable`, `restore(token)`, and `counts(inspectionId)`. A retired assembly restores nothing: `restore` returns `WINDOW_ENDED`.
- `AppComposition.forProcess(context)` keeps the first `Ready` composition of the process. A `Maintenance` result is not kept.
- `history(readable)`: `pastInspections(propertyId)`, `earlierInspections(inspectionId)` and `pane(roomInstanceId, stableId?, earlierInspectionId)`. `:app` answers `readable` with `PhotoRuntimeStorage.photoReadable()`, which asks `MediaFileStore.photoAssetExists` under the media root.
- `photoRun()`: `replace(oldPhotoId, plan, photoId, source, exifTimeMs, discard)`, `items(inspectionId, roomInstanceId)` and `save(inspectionId, roomInstanceId, stableId, rateOk, plan, photoId, source, exifTimeMs, discard)`. A write returns `PhotoWrite.Done(result)` or `PhotoWrite.Unavailable`.
- `CaptureDefaultsStore.read()` and `write(defaults)` keep the codec form in the preferences file `capture_defaults`.
- `photoCleanup().run(mediaRoot, deleter, syncAssetParentDirectory)` runs `PhotoOrphanCleanupRunner` on the assembly database and returns its report. `CompositionResult.Ready.photoCleanup` (internal) holds it for the worker; `AppServices` does not.
- `discardedDraftPhotos().removeEnded()` returns the number of photos it soft-deleted. `photoCleanup()` calls it before `PhotoOrphanCleanupRunner.run`.
- `PhotoOrphanCleanupWorker.execute(compose, cleanup, retryable)` runs one cleanup on the composition that `compose` returns. For `Maintenance` the open step throws `RecoveryPending`, so a run opens no database and retries.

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
- specs/tasks/T2-CAP2-PAGE-RUN-STATUS.md, T2-CAP2-PAGE-RUN-FLOW.md, T2-CAP2-UNDO-WINDOW-6S.md (new, issue #709)
- context/DESIGN.md
- specs/tasks/T2-CAP2-SCHEMA-V7.md, T2-CAP2-POLICY-STORE.md, T2-CAP2-ITEM-PHOTO-SQL.md, T2-CAP2-ITEM-PHOTO.md, T2-CAP2-RUN-ITEMS.md, T2-CAP2-RUN-SAVE.md, T2-CAP2-PHOTO-REPLACE.md (new, wave 3)
- specs/tasks/T2-CAP2-COMPARE-EARLIER.md, T2-CAP2-COMPARE-PANES.md, T2-CAP2-DRAFT-DISCARD-SQL.md, T2-CAP2-DRAFT-DISCARD.md, T2-CAP2-DRAFT-CREATE.md, T2-CAP2-DRAFT-CLEANUP.md, T2-CAP2-DEFAULTS-STORE.md (new, wave 3)
- specs/tasks/T2-CAP2-SVC-PANE-MARK.md (new, fix 6 of issue #706). It changes ComparePanes.kt, ComparePanesTest.kt and ImportDraftHistoryTest.kt.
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
- specs/tasks/T2-CAP2-SVC-DRAFT-START.md, T2-CAP2-SVC-DRAFT-DISCARD.md, T2-CAP2-SVC-HISTORY.md, T2-CAP2-SVC-HISTORY-PORT.md, T2-CAP2-SVC-RETAKE.md, T2-CAP2-SVC-PHOTO-RUN.md, T2-CAP2-SVC-PHOTO-CLEANUP.md, T2-CAP2-SVC-CLEANUP-READY.md, T2-CAP2-SVC-CLEANUP-DB.md, T2-CAP2-SVC-DRAFT-CLEANUP.md, T2-CAP2-SVC-DEFAULTS.md (new, wave 2b services)
- android/core/src/main/kotlin/nz/myinspection/core/application/ApplicationAssembly.kt, Drafts.kt (new), History.kt (new), PhotoRun.kt (new), PhotoCleanup.kt (new), DiscardedDraftPhotos.kt (new)
- android/core/src/test/kotlin/nz/myinspection/core/application/CommandSurfaceTest.kt, DraftsCommandTest.kt (new), HistoryReadsTest.kt (new), PhotoRunCommandTest.kt (new), PhotoCleanupTest.kt (new), DiscardedDraftPhotosTest.kt (new)
- android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt and android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppCompositionTest.kt
- android/app/src/debug/kotlin/nz/myinspection/app/platform/composition/TemplateAssetProbeActivity.kt
- android/app/src/main/kotlin/nz/myinspection/app/media/PhotoOrphanCleanupWorker.kt, PhotoRuntimeStorage.kt, and in its test directory PhotoOrphanCleanupWorkerTest.kt (new) and PhotoRuntimeStorageTest.kt (new)
- android/core/src/test/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupWiringTest.kt, and android/core/build.gradle.kts for its new test input
- android/app/src/main/kotlin/nz/myinspection/app/feature/settings/defaults/CaptureDefaultsStore.kt (new) and android/app/src/test/kotlin/nz/myinspection/app/feature/settings/defaults/CaptureDefaultsStoreTest.kt (new)
- specs/tasks/T2-CAP2-UI-ROOT.md, T2-CAP2-UI-NAV.md, T2-CAP2-UI-HOST.md, T2-CAP2-UI-BAR.md, T2-CAP2-SVC-PROPERTIES.md, T2-CAP2-UI-PROPERTIES.md, T2-CAP2-UI-PROPERTY-FORM.md (new, first screen set of issue #706)
- specs/tasks/T2-CAP2-UI-PROPERTY-SAVE.md, T2-CAP2-UI-PROPERTY-CONTROLS.md, T2-CAP2-UI-PROPERTY-CREATE.md, T2-CAP2-UI-PROPERTY-HUB.md, T2-CAP2-UI-PROPERTY-DRAFT-FIRST.md (new, second screen set of issue #706)
- android/app/src/main/kotlin/nz/myinspection/app/MainActivity.kt, AppRoot.kt (new), navigation/AppNavigation.kt (new), navigation/AppHost.kt (new), navigation/FieldLedgerNavigationBar.kt (new), and in feature/property/ PropertiesScreen.kt, PropertiesState.kt, PropertyForm.kt (new), with one new test class for each file that holds no composable
- The second screen set adds PropertySave.kt, PropertyExit.kt, PropertyCreateScreen.kt and PropertyHubScreen.kt in feature/property/, ui/theme/FieldLedgerAlertDialog.kt, PropertySaveTest.kt and PropertyExitTest.kt. It changes AppRoot.kt, ui/theme/FieldLedgerControls.kt and files of the first set.
- specs/tasks/T2-CAP2-SVC-CAPTURE-READ.md, T2-CAP2-UI-SETUP-FORM.md, T2-CAP2-UI-SETUP.md, T2-CAP2-UI-CAPTURE-STATE.md, T2-CAP2-UI-STATUS-SAVE.md, T2-CAP2-UI-CAPTURE-ROOMS.md (new, third screen set of issue #706)
- specs/tasks/T2-CAP2-UI-BACK-ARROW.md (new). It adds FieldLedgerTopAppBar.kt and changes AppHost.kt, AppNavigation.kt, PhotoQualitySettings.kt, AppNavigationTest.kt and the flow and skill verify-main-screen.
- specs/tasks/T2-CAP2-UI-SETUP-TIME.md (new, issue #1028). The card changes InspectionSetup.kt, InspectionSetupScreen.kt, InspectionSetupTest.kt, context/DESIGN.md and the flow and skill verify-main-screen.
- specs/tasks/T2-CAP2-UI-DEFAULTS-RULES.md (new, fix 7 of issue #706). It adds DefaultsPage.kt and its test class in feature/settings/defaults/.
- specs/tasks/T2-CAP2-UI-SETTINGS.md (new). It changes AppHost.kt, AppNavigation.kt, FieldLedgerNavigationBarTest.kt and the flow and skill verify-main-screen.
- specs/tasks/T2-CAP2-UI-DISCARD-CALLS.md and T2-CAP2-UI-DISCARD-RULES.md (new, fix 5 of issue #706). They add DraftCalls.kt and DraftDiscarding.kt in feature/property/, each with its test class.
- The third screen set adds CaptureReads.kt and CaptureReadsTest.kt in `:core`, and in feature/inspection/ InspectionSetup.kt, InspectionSetupScreen.kt, CaptureState.kt, CapturePage.kt and CaptureScreen.kt, with one new test class for each file that holds no composable. It changes InspectionRepository.kt, the two AppComposition files, CommandSurfaceTest.kt and files of the first two sets.
- specs/tasks/T2-CAP2-UI-PLACE-RULES.md (new, fourth screen set of issue #706)
- specs/tasks/T2-CAP2-UI-REVIEW-RULES.md and T2-CAP2-UI-FINISH-RULES.md (new, first cards of issue #771)
- specs/tasks/T2-CAP2-UI-COMPARE-RULES.md and T2-CAP2-UI-COMPARE-WORDS.md (new, fix 6 of issue #706). They add CompareChoice.kt and CompareWords.kt in feature/inspection/, each with its test class.
- specs/tasks/T2-CAP2-UI-PAGE-STEPS.md, T2-CAP2-UI-NOTE-RULES.md, T2-CAP2-UI-NOTE-RECOVERY.md and T2-CAP2-UI-STATUS-BUTTONS.md (new, fourth screen set of issue #706)
- specs/tasks/T2-CAP2-UI-NOTE-STORE.md, T2-CAP2-UI-NOTE.md, T2-CAP2-UI-NOTE-AUTOSAVE.md, T2-CAP2-UI-PHRASE-RULES.md, T2-CAP2-UI-PHRASES.md and T2-CAP2-UI-RESUME-PLACE.md (new, fourth screen set of issue #706)
- specs/tasks/T2-CAP2-SVC-PHOTO-PORT.md, T2-CAP2-SVC-PHOTO-IMPORT.md, T2-CAP2-UI-PHOTO-SAVE.md and T2-CAP2-UI-PHOTO-ADD.md (new, the photos of issue #706)
- specs/tasks/T2-CAP2-UI-LAST-SHOT-RULES.md (new, fix 4 of issue #706 and gap 1 of issue #709). It adds LastShot.kt and its test class in feature/inspection/.
- specs/tasks/T2-CAP2-SVC-ROOM-PHOTOS.md (new, fix 3 of issue #706). It adds RoomPhotoReads.kt and its test class in core/application/.
- specs/tasks/T2-CAP2-UI-PHOTO-TILE-RULES.md (new, fix 3 of issue #706). It adds PhotoTile.kt and its test class in feature/inspection/, and one value to CaptureItem in CaptureReads.kt.
- specs/tasks/T2-CAP2-UI-REVIEW-PAGE.md and T2-CAP2-UI-REVIEW-FINISH.md (new, the page Review of issue #771)
- specs/tasks/T2-CAP2-SVC-CAMERA-PHOTO.md, T2-CAP2-UI-CAMERA-RULES.md, T2-CAP2-SVC-CAMERA-CUT.md, T2-CAP2-UI-CAMERA-SCREEN.md, T2-CAP2-SVC-PHOTO-ANSWER.md, T2-CAP2-UI-CAMERA-FIT.md, T2-CAP2-SVC-PHOTO-LEFTOVERS.md, T2-CAP2-SVC-PHOTO-SMALL.md, T2-CAP2-SVC-CAMERA-REPLACE.md, T2-CAP2-UI-CAMERA-TAKE.md and T2-CAP2-APP-CAMERA-PERMISSION.md (new, the camera of issue #706)
- The fourth screen set adds CapturePlace.kt, InspectionReview.kt and InspectionFinish.kt in feature/inspection/, each with its test class. It changes CapturePage.kt, CaptureState.kt, their test classes, CaptureScreen.kt, AppHost.kt and the verify skill with its flow.
- android/core/src/main/kotlin/nz/myinspection/core/application/Properties.kt (new) and PropertiesCommandTest.kt (new)
- specs/tasks/T2-CAP2-SVC-ROOM-COUNT.md (new, fix 2 of issue #706). It adds RoomCounts.kt and its test class in core/application/, and changes DraftDiscard.kt and DraftDiscardTest.kt.
- .claude/skills/verify-main-screen/SKILL.md and scripts/ui-verify-main-screen.ps1
- specs/tasks/T2-CAP2-DB-JOURNAL-MODE.md (new, issue #710), android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppDatabaseDriver.kt (new) and android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppDatabaseDriverTest.kt (new). The card also changes AppComposition.kt, the debug template probe, the wiring test, android/core/build.gradle.kts and docs/DATABASE-DESIGN.md.
- specs/tasks/T2-CAP2-DB-KEEP-DAMAGED-FILE.md (new, issue #773). The card changes AppDatabaseDriver.kt, AppDatabaseDriverTest.kt and docs/DATABASE-DESIGN.md.
- specs/tasks/T2-CAP2-UI-OPEN-FAILED.md (new, follow-up of issue #773). The card changes AppRoot.kt, AppRootTest.kt, AppComposition.kt, AppDatabaseDriver.kt and AppDatabaseDriverTest.kt.
- specs/tasks/T2-CAP2-DB-BEGIN-PROBE.md (new, issue #947). The card adds TransactionProbe.kt and TransactionProbeTest.kt for the debug build, and a mode of the debug template probe.
- specs/tasks/T2-CAP2-DB-BEGIN-GUARD.md (new, issue #947). The card changes AppDatabaseDriver.kt, AppDatabaseDriverTest.kt, TemplateAssetProbeActivity.kt and PhotoOrphanCleanupWiringTest.kt.
- specs/tasks/T2-CAP2-DB-LOST-WRITES.md (new, issue #1011). The card changes Properties.kt, ReportPublisher.kt, PropertiesCommandTest.kt and ReportPublisherTest.kt.
- specs/tasks/T2-CAP2-SVC-IMPORT-SCRATCH.md (new, issues #901 and #952). The card changes PhotoImport.kt, PhotoRuntimeStorage.kt, AppComposition.kt, PhotoImportTest.kt, AppCompositionTest.kt and PhotoOrphanCleanupWiringTest.kt.
- specs/tasks/T2-CAP2-UI-RUN-RULES.md (new, fix 4 of issue #706). It adds PhotoRound.kt and its test class in feature/inspection/.
- specs/tasks/T2-CAP2-SVC-CAMERA-RUN.md (new, fix 4 of issue #706). It changes PhotoRun.kt, PhotoRunCommandTest.kt and PhotoImportTest.kt.

## Order of work
The numbered order is a suggested schedule; depends_on in section 7 is binding.
1. The registration commit adds this plan and the four cards. It changes no existing card.
2. The four cards run in any order. No two of them change the same file.
3. The revision of 2026-12-13 registers wave 2a, the five page-contract cards. They run in the serial order of section 7, because each changes `context/DESIGN.md`. Each asks the owner its own questions before it edits a line.
4. Wave 3 follows wave 2a, wave 2b follows wave 3, and wave 4 follows wave 2b. Each is a revision of this plan, registered after the wave before it has merged. T2-CAP2-PUBLISH-SYNC (issue #704) syncs the photo directory at publication. It runs before the photo ingest port (W1) and screen fix 4.
5. The revision of 2026-12-14 registers wave 3, the fourteen core cards. The three frozen cards run one at a time, each after its owner ruling: T2-CAP2-SCHEMA-V7, then T2-CAP2-ITEM-PHOTO-SQL, then T2-CAP2-DRAFT-DISCARD-SQL. The other cards follow depends_on.
6. The revision of 2026-12-22 registers the eleven wave 2b service cards (issue #703). Ten of them run one after the other in depends_on order. T2-CAP2-SVC-DEFAULTS shares no file and runs in parallel.
7. A later revision registers the wave 2b screen cards (issue #706), after the service cards are agreed. T2-CAP2-PAGE-RUN-STATUS and T2-CAP2-PAGE-RUN-FLOW (issue #709) change the page contracts in `context/DESIGN.md` and in this plan. Both merge before any screen card is written. The revision of 2026-12-23 registers the first seven cards: screen fix 1 and the first part of screen fix 1a. They run in depends_on order. A second revision of 2026-12-23 registers the five other cards of screen fix 1a, which also run in depends_on order. A revision of 2026-12-24 registers six cards for screen fix 2 and the first part of screen fix 3. Four of them change no file of the property cards and run beside those of fix 1a. A later revision registers the other screen fixes.
8. The revision of 2026-12-23 for issue #710 registers T2-CAP2-DB-JOURNAL-MODE. It runs after T2-CAP2-SVC-CLEANUP-DB and before the timing harness of wave 4.
9. Stage B and stage C follow, each after its entry gate.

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
| T2-CAP2-UNDO-WINDOW-6S | MUST | `DraftDiscard`, its tests and section 5 (issue #709): the Undo window lasts 6 s | - | before screen fix 5 | 120 (26) |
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
7. `T3-HISTORY-COMPARE` keeps status todo. T2-CAP2-COMPARE-EARLIER and T2-CAP2-COMPARE-PANES hold its core part. The revision that registers the wave 2b screens supersedes it (T2-CAPTURE-UI and T3-HISTORY-COMPARE, below).
8. `DraftDiscard.create` refuses a second draft of a property (T2-CAP2-DRAFT-CREATE). `createInspection` itself does not. `Drafts.start` routes the draft creation of the capture screens through `create` (T2-CAP2-SVC-DRAFT-START). `ImportDraftWriter` and `ImportCommitter` of report import still call `createInspection`. The card that gives report import an app caller routes them through the one `DraftDiscard` of the assembly.
9. The draft row of a discarded draft stays in the database. A purge of old discarded drafts belongs to a retention card.

### Wave 2b services (issue #703)
Design A of issue #703: one small interface group for each fix in `nz.myinspection.core.application`, built by an extension of `ApplicationAssembly` as `roomSaver()` is. `AppServices` holds each group that a screen calls. `CompositionResult.Ready` holds `PhotoCleanup` for the worker, because it takes the media root.
The design holds for the five fixes. Each `:core` group takes the assembly database. `CommandSurfaceTest` walks the groups that `AppServices` holds, and `DiscardedDraftPhotos`, with no finding. Their result types name only strings, numbers, booleans, enums and other result types. `PhotoCleanup` takes the media root and the file adapters of `:app`, so it is not a root of that walk. Fix 5 moves the cleanup worker onto the composition of the process, so the worker gets no database and the process keeps one connection.
Fix 4 is no group. `CaptureDefaultsStore` lives in `:app`, as the photo quality store does, and a screen builds it from its context.

| Card | Fix of #703 | Output | depends_on | Parallel window | Budget (prototype) |
|---|---|---|---|---|---|
| T2-CAP2-SVC-DRAFT-START | 1 | `Drafts.start` with the photo policy as a parameter, through the one `DraftDiscard` of the assembly | - | W2b-1 | 120 (118) |
| T2-CAP2-SVC-DRAFT-DISCARD | 1 | `Drafts.activeDraft`, `discard`, `restore` and `counts`; `AppServices.drafts`; `AppComposition.forProcess` | T2-CAP2-SVC-DRAFT-START | W2b-2 | 120 (105) |
| T2-CAP2-SVC-HISTORY | 2 | `History`: past inspections, earlier inspections and panes, with the photo port as a parameter | T2-CAP2-SVC-DRAFT-DISCARD | W2b-3 | 120 (98) |
| T2-CAP2-SVC-HISTORY-PORT | 2 | `AppServices.history`; `PhotoRuntimeStorage.photoReadable()` builds the port in the media package | T2-CAP2-SVC-HISTORY | W2b-4 | 120 (42) |
| T2-CAP2-SVC-RETAKE | 3 | `PhotoWrite` and `PhotoRun.replace` through the gate | T2-CAP2-SVC-HISTORY-PORT | W2b-5 | 120 (119) |
| T2-CAP2-SVC-PHOTO-RUN | 3 | `PhotoRun.items` and `PhotoRun.save`: the rating and the photo commit together or not at all; `AppServices.photoRun` | T2-CAP2-SVC-RETAKE | W2b-6 | 120 (70) |
| T2-CAP2-SVC-PHOTO-CLEANUP | 5 | `PhotoCleanup`: the orphan cleanup on the assembly database, with the media root and the file adapters as parameters | T2-CAP2-SVC-PHOTO-RUN | W2b-7 | 120 (112) |
| T2-CAP2-SVC-CLEANUP-READY | 5 | `Ready.photoCleanup` for the worker; `AppServices` does not hold it | T2-CAP2-SVC-PHOTO-CLEANUP | W2b-8 | 120 (16) |
| T2-CAP2-SVC-CLEANUP-DB | 5 | The cleanup worker runs `Ready.photoCleanup` of `forProcess` on its media root, opens no driver, and retries with no database under `Maintenance` | T2-CAP2-SVC-CLEANUP-READY | W2b-9 | 120 (113) |
| T2-CAP2-SVC-DRAFT-CLEANUP | 5 | `DiscardedDraftPhotos.removeEnded`; `photoCleanup` runs it before the orphan cleanup | T2-CAP2-SVC-CLEANUP-DB, T2-CAP2-SVC-DRAFT-DISCARD | W2b-10 | 120 (96) |
| T2-CAP2-SVC-DEFAULTS | 4 | `CaptureDefaultsStore` in `:app`: the seven settings read back equal, and a failed commit returns false | - | W2b-1 | 120 (103) |

Each budget is the owner limit of 2026-12-22: 120 added plus deleted lines by `git diff --numstat`, tests included and the card file not counted.
The count in brackets is the changed lines of the prototype of 2026-12-22 or 2026-12-23. The base is 5ec6c51d. The ten serial prototypes were stacked in depends_on order. T2-CAP2-SVC-DEFAULTS came last and shares no file with them.
Fixes 1, 2 and 3 do not fit in 120 lines, so each is split into two cards. Fix 5 is split into four: the `:core` use case, its place on `Ready`, the worker of `:app`, and the draft step. With the checks that Codex asked for in round 3, the worker card measured 125 lines, so `Ready.photoCleanup` moved to T2-CAP2-SVC-CLEANUP-READY. Each card has its own tests and its own DoD. No test was removed and no statement was joined to fit. One KDoc of T2-CAP2-SVC-RETAKE was reworded from four lines to one.
A card reverts alone while no later card of the chain has merged. Once a later card has merged, the cards revert in reverse depends_on order (open item W10). T2-CAP2-SVC-DEFAULTS reverts alone at any time.
The serial cards change `CommandSurfaceTest.kt`, `AppComposition.kt`, `AppCompositionTest.kt`, `PhotoCleanup.kt` or `PhotoCleanupTest.kt`, so depends_on serializes them. T2-CAP2-SVC-PHOTO-CLEANUP adds only new files; it joins the chain so that the four fix-5 cards merge in one order. T2-CAP2-SVC-DRAFT-CLEANUP also needs the one `DraftDiscard`.
T2-CAP2-SVC-DRAFT-DISCARD puts each group of `AppServices` and of `compose` on its own line. Each later card adds one line to each and changes no line of another group.

### Wave 2b screens (issue #706), four sets registered
| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-UI-ROOT | 1 | `MainActivity` composes once off the main thread and shows the host or the maintenance state | - | 120 (114) |
| T2-CAP2-UI-NAV | 1 | `AppNavigation`: one page stack for each of the three destinations | - | 120 (114) |
| T2-CAP2-UI-HOST | 1 | `AppHost`: the page on top, system Back, the saved form, the way to the skeleton | T2-CAP2-UI-ROOT, T2-CAP2-UI-NAV | 120 (104) |
| T2-CAP2-UI-BAR | 1 | The navigation bar with Properties, Schedule and Settings | T2-CAP2-UI-HOST | 120 (103) |
| T2-CAP2-SVC-PROPERTIES | 1a | `AppServices.properties`: create a property, list the active ones (W2) | - | 120 (116) |
| T2-CAP2-UI-PROPERTIES | 1a | The property list, its empty state and a failed read | T2-CAP2-UI-BAR, T2-CAP2-SVC-PROPERTIES | 120 (119) |
| T2-CAP2-UI-PROPERTY-FORM | 1a | `PropertyForm`: the answers, the inline errors and the save | T2-CAP2-SVC-PROPERTIES | 120 (91) |

The prototype date is 2026-12-23 and the base is 82097f39. The count in brackets is the changed lines, and the card file does not count.
T2-CAP2-SVC-PROPERTIES shares `CommandSurfaceTest.kt` with T2-CAP2-SVC-RETAKE and T2-CAP2-SVC-DRAFT-CLEANUP, and the two `AppComposition` files with T2-CAP2-SVC-PHOTO-RUN and T2-CAP2-SVC-CLEANUP-READY. It runs in parallel with none of these four, in either order.
The second set, of the same date, holds the rest of fix 1a. Its prototypes stand on c962e829 and the prototypes of the three open cards of the first set:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-UI-PROPERTY-SAVE | 1a | `PropertySave`: one stored property for a form, no edit during the save; `AppRoot` keeps its state over a new activity | T2-CAP2-UI-PROPERTY-FORM | 120 (116) |
| T2-CAP2-UI-PROPERTY-CONTROLS | 1a | The discard dialog, the labelled radio group and the rule for Cancel and Back | T2-CAP2-UI-PROPERTY-SAVE | 120 (115) |
| T2-CAP2-UI-PROPERTY-CREATE | 1a | The page `Add property` and its button on the list | T2-CAP2-UI-PROPERTIES, T2-CAP2-UI-PROPERTY-CONTROLS | 120 (112) |
| T2-CAP2-UI-PROPERTY-HUB | 1a | `Open property` on each card of the list, and the page of that property | T2-CAP2-UI-PROPERTY-CREATE | 120 (102) |
| T2-CAP2-UI-PROPERTY-DRAFT-FIRST | 1a | A property with an active draft comes first in the list and says so | T2-CAP2-UI-PROPERTY-HUB | 120 (43) |

The page `Add property` with all its parts exceeds 120 lines, so it is split by control. T2-CAP2-UI-PROPERTY-SAVE and T2-CAP2-UI-PROPERTY-CONTROLS add parts that no page shows yet. T2-CAP2-UI-PROPERTY-CREATE then adds the whole page, so no merge shows a part of it.
Fix 1a stays open until T2-CAP2-UI-PROPERTY-DRAFT-FIRST has merged.
No release shows the empty property list before T2-CAP2-UI-PROPERTY-CREATE has merged. No release shows the page of a property before Review with `Finish inspection` (fix 8) has merged, because an inspection that a user starts cannot be finished before that.
T2-CAP2-UI-BACK-ARROW gives the pages `Photo quality`, `Property` and `Skeleton demo` their Back arrow. One later card gives all pages the rest of the top bar, the page transitions, the focus on the heading after a push and the focus on the trigger after a pop. It is not registered.
The third set, of 2026-12-24, holds screen fix 2 and the first part of screen fix 3. Its prototypes stand on 5ab15e5f, the candidates of the two running property cards and the prototypes of the four waiting ones:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-SVC-CAPTURE-READ | 2, 3 | `CaptureReads`: the rooms and items of a draft with their texts, answers and gaps (W9) | - | 120 (111) |
| T2-CAP2-UI-SETUP-FORM | 2 | `InspectionSetup`: the choices of a new Routine inspection, and one start at a time | - | 120 (119) |
| T2-CAP2-UI-SETUP | 2 | `Start inspection` on the property page and the page `New inspection` | T2-CAP2-UI-PROPERTY-DRAFT-FIRST, T2-CAP2-UI-SETUP-FORM | 120 (119) |
| T2-CAP2-UI-CAPTURE-STATE | 2, 3 | The words of the capture page, and the room that a resumed draft opens | T2-CAP2-SVC-CAPTURE-READ | 120 (105) |
| T2-CAP2-UI-STATUS-SAVE | 3 | `CapturePage`: one status save at a time with the stored note, and the hold after a failed save | T2-CAP2-SVC-CAPTURE-READ | 120 (119) |
| T2-CAP2-UI-CAPTURE-ROOMS | 2, 3 | The page of an inspection with its rooms and items, `Continue inspection`, and `AppServices.captureReads` | T2-CAP2-UI-SETUP, T2-CAP2-UI-CAPTURE-STATE | 120 (111) |

T2-CAP2-SVC-CAPTURE-READ and T2-CAP2-UI-SETUP-FORM can start at once. T2-CAP2-UI-CAPTURE-STATE and T2-CAP2-UI-STATUS-SAVE follow the read and run beside each other. T2-CAP2-UI-SETUP and T2-CAP2-UI-CAPTURE-ROOMS change `AppHost.kt`, so they come last and one after the other.
T2-CAP2-UI-CAPTURE-ROOMS shares `AppComposition.kt` with T2-CAP2-DB-JOURNAL-MODE and `CommandSurfaceTest.kt` with T2-CAP2-SVC-DRAFT-CLEANUP. It runs in parallel with neither, in either order.
T2-CAP2-UI-SETUP starts after the owner has answered whether a rental may start an inspection without a recorded tenancy (W2).
The page `INSPECTION_REVIEW` (issue #771) comes with the photo set of 2026-12-28 below. Until T2-CAP2-UI-REVIEW-FINISH no screen can finish an inspection.
The number of bedrooms of a property (fix 2), of 2027-01-02. Until now only tests store it, so each property has one bedroom:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-SVC-ROOM-COUNT | 2 | `RoomCounts`: how many of each repeatable room the next inspection of a property gets. An active draft and an open Undo refuse a change | - | 120 (114) |

It changes `DraftDiscard.kt` and no page, so it runs beside every other card. A page card with the control follows and is not registered. It needs a text in `context/DESIGN.md` and an emulator run.
The fourth set, of 2026-12-24, continues screen fix 3 and starts fix 8. Its cards are registered one part after the other:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-UI-PLACE-RULES | 3 | `CapturePlace`: the place of the user in an inspection as a text of stable ids | T2-CAP2-SVC-CAPTURE-READ | 120 (75) |
| T2-CAP2-UI-REVIEW-RULES | 8 | The texts of Review without a page (issue #771): the items with missing evidence by room, the count, and the label of the action | T2-CAP2-UI-CAPTURE-STATE | 120 (55) |
| T2-CAP2-UI-FINISH-RULES | 8 | `InspectionFinish`: one finish at a time, and the answer of core to it (issue #771) | - | 120 (78) |
| T2-CAP2-UI-PAGE-STEPS | 3 | `CapturePage` holds the next step of the screen until no save is left; the words for a rated item and for a failed save | T2-CAP2-UI-STATUS-SAVE, T2-CAP2-UI-CAPTURE-STATE | 120 (80) |
| T2-CAP2-UI-NOTE-RULES | 3 | The open note without a page: its text is stored before the next step, and it stays until core has it or the user gives it up | T2-CAP2-UI-PAGE-STEPS | 120 (103) |
| T2-CAP2-UI-NOTE-RECOVERY | 3 | After a save with an unclear end the note goes to core only with an answer that a new read gave; the second try and the return to the text | T2-CAP2-UI-NOTE-RULES | 120 (98) |
| T2-CAP2-UI-STATUS-BUTTONS | 3 | `OK` and `Needs attention` with the status sheet, the failed save, and a page that outlives a rotation | T2-CAP2-UI-PAGE-STEPS, T2-CAP2-UI-NOTE-STORE, T2-CAP2-UI-CAPTURE-ROOMS | 120 (114) |
| T2-CAP2-UI-NOTE-STORE | 3 | The open note can be stored without a step; the page tells what is saved and whether core got a rating | T2-CAP2-UI-NOTE-RECOVERY | 120 (77) |
| T2-CAP2-UI-NOTE | 3 | The note of an item with its field, the failure of its save, `Saving…` and `Saved on this device`, the current room in the middle of the strip, and the focus back on the used choice | T2-CAP2-UI-NOTE-STORE, T2-CAP2-UI-STATUS-BUTTONS | 120 (94) |
| T2-CAP2-UI-NOTE-AUTOSAVE | 3 | A save of the typed note after a pause of 2 s, without a new read of the draft, and a request for it at most 10 s after the first unsaved change; the end of the process can lose all edits since the last confirmed save | T2-CAP2-UI-NOTE | 120 (109) |
| T2-CAP2-UI-PHRASE-RULES | 3 | A suggested phrase goes once behind the text of its own note as a sentence, and for 6 s Undo gives back the exact text before it | T2-CAP2-UI-NOTE-AUTOSAVE | 120 (67) |
| T2-CAP2-UI-PHRASES | 3 | The sheet `Suggested phrases` with its headings and filter, and the snackbar with `Undo` | T2-CAP2-UI-PHRASE-RULES | 120 (88) |
| T2-CAP2-UI-RESUME-PLACE | 3 | A continued inspection opens at the room, the position, the item and the open note where the user left it, also in a new process | T2-CAP2-UI-PHRASES, T2-CAP2-UI-PLACE-RULES, T5-ERASURE-RULES | 120 (95) |

T2-CAP2-UI-PLACE-RULES adds two new files, so it runs beside every other registered card. The card that restores the page needs it and follows.
T2-CAP2-UI-FINISH-RULES and T2-CAP2-UI-REVIEW-RULES also add only new files. The first can start at once, and the second follows T2-CAP2-UI-CAPTURE-STATE.
T2-CAP2-UI-PAGE-STEPS, T2-CAP2-UI-NOTE-RULES and T2-CAP2-UI-NOTE-RECOVERY come one after the other. They share no file with T2-CAP2-UI-SETUP and T2-CAP2-UI-CAPTURE-ROOMS, so they can run beside them.
Each card that changes `CaptureScreen.kt`, `AppHost.kt`, `scripts/ui-verify-main-screen.ps1` or the verify-main-screen skill runs alone among the cards that change one of these files. T2-CAP2-UI-SETUP, T2-CAP2-UI-CAPTURE-ROOMS, T2-CAP2-UI-STATUS-BUTTONS, T2-CAP2-UI-SETTINGS and T4-SCHEDULE-PAGE are such cards, and so are T2-CAP2-UI-NOTE, T2-CAP2-UI-NOTE-AUTOSAVE, T2-CAP2-UI-PHRASES and T2-CAP2-UI-RESUME-PLACE.
T2-CAP2-UI-NOTE-STORE follows T2-CAP2-UI-NOTE-RECOVERY on the same two files. T2-CAP2-UI-STATUS-BUTTONS needs it and follows.
After T2-CAP2-UI-NOTE these cards run one after the other in depends_on order, because each changes `CapturePage.kt` or `CaptureScreen.kt`.
When the process ends, all edits of the open note since its last confirmed save can be lost. The page requests a save 2 s after the last change and at most 10 s after the first unsaved one. No fixed limit holds for text typed while a save, a read, a second try or an open failure blocks the storage, and text after Keep editing that the user does not change again.
The photo set, of 2026-12-28, lets a user add each photo that finalize needs (fix 3). It takes the photo from the picker of Android first, because that needs no permission and no preview:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-SVC-PHOTO-PORT | 3 | `PhotoRun` gives the path context and the stored files of a photo, and records a room photo or an item photo outside a photo run (W1) | - | 120 (114) |
| T2-CAP2-SVC-PHOTO-IMPORT | 3 | `PhotoImport` stores one chosen photo, and both pipelines record through `PhotoRun` | T2-CAP2-SVC-PHOTO-PORT | 120 (113) |
| T2-CAP2-UI-PHOTO-SAVE | 3 | `CapturePage` stores a chosen photo between its other saves and holds a failed one until the user answers; the words for a failed photo | T2-CAP2-UI-PHRASE-RULES | 120 (112) |
| T2-CAP2-UI-PHOTO-ADD | 3 | `Import room photo` and `Import photo` on each item that needs one, with the picker and the message after a failure | T2-CAP2-SVC-PHOTO-IMPORT, T2-CAP2-UI-PHOTO-SAVE, T2-CAP2-UI-RESUME-PLACE | 120 (100) |
| T2-CAP2-UI-REVIEW-PAGE | 8 | The page `INSPECTION_REVIEW` with the items that need evidence, opened from the last room; a row goes back to its item (issue #771) | T2-CAP2-UI-PHOTO-ADD, T2-CAP2-UI-REVIEW-RULES | 120 (86) |
| T2-CAP2-UI-REVIEW-FINISH | 8 | `Finish inspection` with its question, one finish at a time, and the answer of core (issue #771) | T2-CAP2-UI-REVIEW-PAGE, T2-CAP2-UI-FINISH-RULES | 120 (95) |

The first two change no file of the capture page, so they run beside every card of the fourth set. T2-CAP2-UI-PHOTO-SAVE runs beside no card that changes `CapturePage.kt`. T2-CAP2-UI-PHOTO-ADD changes the four shared files above and runs alone among such cards. T2-CAP2-UI-REVIEW-PAGE and T2-CAP2-UI-REVIEW-FINISH do the same and follow it. After T2-CAP2-UI-REVIEW-FINISH a user can finish an inspection with room photos.
T2-MEDIA-SYMLINK-PROOF adds one test and changes no source file. The checks that it proves for a file link are merged, and only the app writes into its private folder. So no card of this set waits for it. It is due before the first release in which a user can store a photo.
The camera set, of 2026-12-29, lets a user take a photo for a room or an item with the camera (fix 3). One tap on the shutter saves the photo, and `Retake` replaces it. The import stays the way on without the permission or the camera:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-SVC-CAMERA-PHOTO | 3 | `CameraPhotos` stores one photo of the camera from memory, with the time of the shutter | T2-CAP2-SVC-PHOTO-IMPORT | 120 (100) |
| T2-CAP2-UI-CAMERA-RULES | 3 | `CameraPage` takes and stores one photo at a time, keeps a photo that core did not take, and lets Close wait for the save | T2-CAP2-UI-PHOTO-SAVE | 120 (100) |
| T2-CAP2-SVC-CAMERA-CUT | 3 | `CameraPhotos` stores only the part of a photo that the preview showed, and tells which photo size fits the memory | T2-CAP2-SVC-CAMERA-PHOTO | 120 (86) |
| T2-CAP2-UI-CAMERA-SCREEN | 3 | The page `CAMERA_CAPTURE` with the live preview, the shutter, Close and one message. A tap stores what the preview shows. Nothing opens the page yet | T2-CAP2-SVC-CAMERA-CUT, T2-CAP2-UI-CAMERA-RULES | 120 (100) |
| T2-CAP2-SVC-PHOTO-ANSWER | 3 | A photo that core recorded counts as stored, whatever its cleanup does. A save that runs out of memory ends with a problem and not with the app | T2-CAP2-UI-CAMERA-SCREEN, T5-RESTORE-QUIET-PHOTOS | 120 (114) |
| T2-CAP2-UI-CAMERA-FIT | 3 | Close, `Try again` and the shutter stay whole at each text size, upright and sideways. A message that does not fit scrolls in its own region | T2-CAP2-UI-CAMERA-SCREEN | 120 (104) |
| T2-CAP2-SVC-PHOTO-LEFTOVERS | 3 | The daily photo cleanup deletes the unfinished files that a save left when Android ended the app (issue #924) | T5-RESTORE-QUIET-PHOTOS | 120 (109) |
| T2-CAP2-SVC-IMPORT-SCRATCH | 3 | The first Ready of a process deletes the copies of originals that an import left (issues #901 and #952) | T2-CAP2-SVC-PHOTO-IMPORT, T2-CAP2-SVC-CAMERA-PHOTO, T5-RESTORE-COMPOSITION | 100 (74) |
| T2-CAP2-SVC-PHOTO-SMALL | 3 | A page gets a stored photo by its id as a small picture | T2-CAP2-SVC-PHOTO-ANSWER | 120 (38) |
| T2-CAP2-SVC-CAMERA-REPLACE | 3 | `CameraPhotos` puts a new photo in the place of a stored one, in one step of core | T2-CAP2-SVC-PHOTO-ANSWER | 120 (58) |
| T2-CAP2-UI-CAMERA-TAKE | 3 | `Take photo` and `Take room photo` above the import, with the permission and the message without it | T2-CAP2-UI-CAMERA-FIT, T2-CAP2-SVC-PHOTO-ANSWER | 120 (81) |
| T2-CAP2-APP-CAMERA-PERMISSION | 3 | The manifest of a release asks for the permission `CAMERA`, and a device without a camera can still install the app | T2-CAP2-UI-CAMERA-TAKE | 60 (11) |

T2-CAP2-SVC-CAMERA-PHOTO changes only files of the media package, so it runs beside each card that changes a page. T2-CAP2-UI-CAMERA-RULES only adds files, so it runs beside each other card. T2-CAP2-SVC-CAMERA-CUT changes only files of the media package. T2-CAP2-UI-CAMERA-SCREEN changes none of the four shared files above, so it runs beside T3-REPORT-PAGE. T2-CAP2-UI-CAMERA-FIT changes `CameraScreen.kt` and debug files, so it runs beside T2-CAP2-SVC-PHOTO-ANSWER. T2-CAP2-SVC-PHOTO-LEFTOVERS changes the photo cleanup and no page, and no card waits for it. T2-CAP2-SVC-PHOTO-SMALL changes no page. T2-CAP2-SVC-CAMERA-REPLACE changes no page. T2-CAP2-UI-CAMERA-TAKE changes the four shared files and runs alone among such cards. After it a user can take each photo that finalize needs, in a debug build.
The read behind the photo tile of the capture page (fix 3), of 2027-01-02. It only adds files, so it runs beside every other card:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-SVC-ROOM-PHOTOS | 3 | `RoomPhotoReads`: the stored photos of a room of a draft, each with its id, item, path, source, time and mark | - | 120 (99) |

The rules of the photo tile (fix 3), of 2027-01-03. The card changes no page, so it runs beside every other card:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-UI-PHOTO-TILE-RULES | 3 | `photoTile`: the photos that the tile of an item shows, also for an item that uses the room photo, and when an empty tile is required | - | 120 (102) |

T2-CAP2-UI-PHOTO-TILE follows both and is not registered. It shows a stored photo on the capture page, with its emulator run.
The first two cards of the photo run (fix 4), of 2027-01-02. They share no file. T2-CAP2-UI-RUN-RULES only adds files, so it runs beside every other card:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-UI-RUN-RULES | 4 | `PhotoRound`: the items of a room that need a photo, one after the other, with the position, `Skip` and the count at the end | - | 120 (105) |
| T2-CAP2-SVC-CAMERA-RUN | 4 | `PhotoRun.inRun`: the camera and the import store an item photo of a run with its OK rating in one transaction, and a repeated photo adds nothing twice | - | 120 (88) |

T2-CAP2-UI-RUN-PAGE follows both and is not registered. It gives the run to the camera page, with its emulator run. It offers no privacy mark for a new photo of a run until `PhotoRun.save` takes one.
The rules of the last photo on the camera page (fix 4), of 2027-01-02. The card only adds files, so it runs beside every other card:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-UI-LAST-SHOT-RULES | 4 | `LastShot`: the last photo with the status of its item, and one tap that stores a defect while the photo run goes on | - | 120 (118) |

T2-CAP2-UI-RUN-PAGE needs this card too, for the panel of the last photo.
The order after this set, not registered:
1. T2-CAP2-UI-GAP-JUMP adds the tap on the missing evidence. It opens the room of the first gap and puts the focus on the exact missing control. It needs only T2-CAP2-UI-PHOTO-ADD: each kind of gap then has a control on the page. The rest of the photos (fix 3) can come after Review: the choice `Contains tenant belongings` of a photo; the photo tile of an item with `MEDIA_PREVIEW`. The camera set holds the camera page with its permission, and two buttons take the place of a sheet that offers the camera and the import.
   Core orders the gaps by room and item, and within an item by rating, photo, room photo and note. So the first gap is soon a missing photo, and before the photo controls each jump would stop there.
2. A read in `:core` that gives the same answer as finalize (issue #771). A draft without a gap can still be refused. Finalize also checks for a room without its record and for a status that the type or the item does not allow, and it does not count a photo that names only the id of its item. No page of the app writes such a draft. Finalize stays the authority, and Review shows its refusal after the confirmation. The new read uses `CompletenessPort`, and Review then takes its missing items from it.
3. The photo run (fix 4), `Past inspections` and `Discard draft` (fix 5), and compare (fix 6). The Defaults page (fix 7) can come at any time.
Three cards beside the sets, the first two of 2026-12-24 and the third of 2027-01-02:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-UI-SETTINGS | - | Settings with its first row, `Photo quality`, and the page behind it. The row and the page say `Photo and PDF quality` when a PDF choice exists (ruling of the owner, 2026-12-24) | T2-CAP2-UI-BAR | 120 (39) |
| T2-CAP2-UI-BACK-ARROW | - | A Back arrow with the name of the page below on three pages, and one title on `Photo quality` | T4-SCHEDULE-FIRST-INSPECTION | 120 (104) |
| T2-CAP2-UI-SETUP-TIME | 2 | A new inspection gets the time of the tap on `Start inspection`, and the page `New inspection` shows the current time when it comes back (issue #1028) | T2-CAP2-UI-SETUP | 80 (39) |

T2-CAP2-UI-SETTINGS has merged. The first two change `AppHost.kt` and `AppNavigation.kt`, so each runs beside no card of the sets that changes one of them. The Defaults page (fix 7) and the Backup page each add their own row to Settings.
The Schedule page is in `plans/schedule-notice-ui-verification.md` (T4-SCHEDULE-PAGE).
The rules of `Discard draft` (fix 5), of 2027-01-02. They only add files, so they run beside every other card:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-UI-DISCARD-CALLS | 5 | The words of the question `Discard draft` with the counts of the draft, and the answers of core to a discard and its undo in words | - | 120 (67) |
| T2-CAP2-UI-DISCARD-RULES | 5 | `DraftDiscarding`: one discard for each confirmed question, the question stays after a failure, and the undo lasts for 6 s | T2-CAP2-UI-DISCARD-CALLS | 120 (119) |

The page card of fix 5, T2-CAP2-UI-DISCARD-PAGE, follows, with the action on the property page, the dialog, the message and the emulator run. It is not registered.
The rules of compare mode (fix 6), of 2027-01-02. They only add files, so they run beside every other card:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-UI-COMPARE-RULES | 6 | `CompareChoice`: the one or two earlier inspections that compare mode shows, its first choice, its chips and its layout | - | 120 (84) |
| T2-CAP2-UI-COMPARE-WORDS | 6 | The words for an earlier inspection and for a pane without a photo, and a failed pane when its read fails | - | 120 (49) |

Two more cards follow and are not registered. A card in `:core` adds the privacy mark of the photo to `EarlierPane`, because the list holds inspections of other tenancies too. Then the page card adds the switch, the compare bar, the panes and the emulator run.
The rules of the Defaults page (fix 7), of 2027-01-02. The card only adds files, so it runs beside every other card:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-UI-DEFAULTS-RULES | 7 | `DefaultsPage`: the seven settings with their words, one write for each choice, and what stays after a failed read or write | - | 120 (118) |

The page card adds the row in Settings, the page with its controls and the emulator run. It is not registered.
Screen fixes 4 to 7 and the page of fix 8 are named below and not registered. T2-CAPTURE-UI and T3-HISTORY-COMPARE stay as they are, because the four sets replace neither in full.

Each screen card is at most 120 changed lines; a fix that does not fit is split by state or by control.
T2-CAP2-PAGE-RUN-STATUS and T2-CAP2-PAGE-RUN-FLOW (issue #709) merge before any screen card is written (W5).
The skeleton stays reachable from the host of fix 1 until fix 3 merges. Fix 3 deletes the skeleton package, and `verify-main-screen` then checks that the launcher opens the new host.
Issue #706 sets the checks. Each screen card starts with a failing test and ends with an emulator check on Pixel_6, `verify-main-screen` and `scripts/ui-verify-android.ps1`, with screenshots. After fix 4, a physical phone measures three targets of section 1: 1 tap for a good item in the photo run, 1 s or less from the shutter to the next item, and 0 items lost in 200 forced kills. The record gives the sample count, p50, p95 and the phone model. A Routine inspection ends with Review and `Finish inspection` (`context/DESIGN.md`, lines 1034 and 1035), so the independent check waits for fix 8. After fixes 7 and 8, a person who is neither the owner nor a developer completes a Routine inspection offline without help, and the record holds the time, the errors and each request for help.

| Fix | Screen | Service cards | Also needs |
|---|---|---|---|
| 1 | Root: `MainActivity` calls `AppComposition.forProcess` and shows `Maintenance` or a navigation host | T2-CAP2-SVC-DRAFT-DISCARD | shares the host with #656 |
| 1a | Property: create or choose the property of an inspection (open item W2) | T2-CAP2-SVC-PROPERTIES | fix 1; the cards of both sets above |
| 2 | Start or continue the draft of a property; setup shows `Photo for` as an editable value with the default preselected; leaving keeps the draft | T2-CAP2-SVC-DRAFT-START, T2-CAP2-SVC-DRAFT-DISCARD, T2-CAP2-SVC-DEFAULTS, T2-CAP2-SVC-CAPTURE-READ | fix 1a, T2-CAP2-PAGE-RUN-STATUS (W5); T2-CAP2-UI-SETUP-FORM, T2-CAP2-UI-SETUP, T2-CAP2-UI-CAPTURE-ROOMS |
| 3 | Item card with the photo tile, the status buttons and the notes; a room saves through `RoomSaver`; the skeleton package is deleted | T2-CAP2-SVC-PHOTO-RUN, T2-CAP2-SVC-CAPTURE-READ | fix 2, T2-CAP2-PAGE-RUN-STATUS, open item W1; T2-MEDIA-SYMLINK-PROOF before a release with photos |
| 4 | Photo run: one tap saves, rates OK when the setting is on, and moves on; one tap on the last-shot panel stores an adverse status and the run continues (W5, gap 1); the dock restarts a run while run items remain (W5, gap 2); Retake; ingest off the main thread; camera permission denied keeps an offline path | T2-CAP2-SVC-PHOTO-RUN, T2-CAP2-SVC-RETAKE, T2-CAP2-SVC-DEFAULTS | fix 3, T2-CAP2-PUBLISH-SYNC (#704), T2-CAP2-PAGE-RUN-FLOW (#709), open items W1 and W9, T2-MEDIA-SYMLINK-PROOF; T2-CAP2-PUBLISH-SYNC-TIMING is registered with it |
| 5 | `Past inspections`, now T3-REPORT-SHEET of [report-export-core.md](report-export-core.md); `Discard draft` with the counts, the confirmation and the 6 s Undo | T2-CAP2-SVC-DRAFT-DISCARD, T2-CAP2-SVC-HISTORY-PORT, T2-CAP2-SVC-DRAFT-CLEANUP | fix 2; the 6 s window card (W5); report actions after T3-REPORT-EXPORT-UI |
| 6 | Compare: one toggle, date chips, side-by-side or stacked panes, the five outcomes; the production ghost overlay | T2-CAP2-SVC-HISTORY-PORT, T2-CAP2-SVC-DEFAULTS | fix 3; fix 4 for the camera route of the overlay; T2-CAP2-PAGE-RUN-FLOW (#709, gap 5); T2-GHOST-EDGE-OVERLAY |
| 7 | Defaults page: the seven settings in five groups | T2-CAP2-SVC-DEFAULTS | fix 1 |
| 8 | Review: the review route of the primary journey, with the gaps of the inspection and finalize through `AppServices.finalizer` | none new | the status buttons, the note and the room photo of fix 3; before fix 4; issue #771 |

One service card for fix 6, of 2027-01-02. It changes one file of `:core` and its tests, so it runs beside each screen card:

| Card | Fix | Output | depends_on | Budget (prototype) |
|---|---|---|---|---|
| T2-CAP2-SVC-PANE-MARK | 6 | An earlier pane carries the mark `Contains tenant belongings` of its photo | - | 80 (29) |

### T2-CAPTURE-UI and T3-HISTORY-COMPARE
Both are superseded, not rewritten. In this revision both keep `status: todo` and change no line. Neither can run: T2-CAPTURE-UI waits on T1-SHARE-SCREEN-PRIVACY and T2-MEDIA-SYMLINK-PROOF, and T3-HISTORY-COMPARE waits on T2-CAPTURE-UI.
The first set of 2026-12-23 replaces neither card in full, so it changes neither. The revision that registers the last screen card which replaces one of them does three things for it:
- It sets `superseded_by` on both and keeps `status: todo`, as `T1-APP-BOUNDARY-ASSEMBLY` does.
- It maps each acceptance item to a screen card, to T3-FIELD-UX-ACCEPTANCE or to T2-GHOST-EDGE-OVERLAY, or names a follow-up issue.
- It moves the depends_on of each open dependent to the screen card that delivers the same screen.

The proposed map of T2-CAPTURE-UI:
- A1 setup, capture, review and camera routes: fix 1 the host and its routes, fix 2 setup, fix 3 capture, fix 4 camera, fix 8 review.
- A2 resume rereads the core save and the evidence progress, then restores focus, the expanded item and the scroll position: fix 2 with its read card (W9) for the reread, fix 3 for the restore.
- A3 camera permission denied keeps an offline path: fix 4.
- A4 48dp, 200% text and TalkBack: each screen card, then T3-FIELD-UX-ACCEPTANCE.
- A5 bounded main-thread work with an LRU and performance checks: fix 4 for ingest off the main thread and the thumbnail LRU, fix 6 for the compare thumbnails, and the phone run after fix 4 for the numbers.
- A6 phrase presets, undo, edit, and saved notes kept across a process kill; no recording, dictation or microphone request in release: fix 3, and each screen card keeps the release manifest free of RECORD_AUDIO.
- A7 a real fixture shows that save and evidence errors come from core; no ViewModel or composable gets the database or a storage root; navigation uses T1-APP-BOUNDARY-ASSEMBLY: fix 1 for navigation, and every screen card for the rest.
- Its open dependency T2-MEDIA-SYMLINK-PROOF moves to fixes 3 and 4. T1-SHARE-SCREEN-PRIVACY does not move (U5).

The proposed map of T3-HISTORY-COMPARE:
- A1 previous and baseline with empty and archived panes: fix 6.
- A2 visible controls for every history step: fix 6.
- A3 preview only, with focus return: fix 6.
- A4 offline read: fixes 5 and 6.
- The ghost overlay of its title: fix 6 draws it in production and owns the style setting. T2-GHOST-EDGE-OVERLAY keeps the edge extraction and its debug probe.

The open dependents of T2-CAPTURE-UI are T3-FIELD-UX-ACCEPTANCE, T3-REPORT-EXPORT-UI, T3-REPORT-IMPORT-UI, T4-COMPLIANCE-OVERRIDE-IMPORT and T7-SMOKE-POLISH. Those of T3-HISTORY-COMPARE are T3-FIELD-UX-ACCEPTANCE, T5-LOCAL-MEDIA-RETENTION and T6-TEMPLATES-REST.
`scripts/card-ratchet.ps1` blocks every finding of a changed card that stays active. A changed card that the commit supersedes is read raw, so only a finding that its base text lacks blocks it. The seven dependents stay active and carry 24 historical findings on 5ec6c51d: [CARD-PLAN-REF] in six, [CARD-REQ-DANGLING] in four, and [CARD-SWEEP] in two. The registering revision fixes the findings of each card whose depends_on it moves, in the same commit, and runs the ratchet and `aidlc cards validate` on the result.

### Journal mode of the app database (issue #710)
| Card | Output | depends_on | Budget (prototype) |
|---|---|---|---|
| T2-CAP2-DB-JOURNAL-MODE | `appDatabaseDriver` asks for `journal_mode=TRUNCATE` and `synchronous=FULL`; the debug template probe prints both; `docs/DATABASE-DESIGN.md` holds the measured numbers and the file rule for backup, restore and erasure | T2-CAP2-SVC-CLEANUP-DB | 120 (87) |

The owner chose option A on 2026-12-22: measure both modes on the phone, then pin one. The measurement ran on 2026-12-23 on the owner's SM-A346E.
At the same level FULL, write-ahead logging gives no useful gain. With NORMAL it saves 1 to 3 ms of a target of 1 s, and a power cut can then remove the last saves.
Issue #710 stays open after the merge until the debug probe of the app has printed the values on the owner's phone. That install needs the agreement of the owner.
T2-CAP2-SVC-PROPERTIES also changes `AppComposition.kt`. The two cards do not run in parallel, and either order works.

### Damaged app database (issue #773)
| Card | Output | depends_on | Budget (prototype) |
|---|---|---|---|
| T2-CAP2-DB-KEEP-DAMAGED-FILE | A corruption report deletes no file: `JournalModeCallback` overrides the inherited handler with an empty one | T2-CAP2-DB-JOURNAL-MODE | 50 (37) |
| T2-CAP2-UI-OPEN-FAILED | `AppRoot` shows that the records could not be opened, with `Try again`, when SQLite fails at the start | T2-CAP2-DB-KEEP-DAMAGED-FILE | 120 (94) |

After the first card the app crashes at a start whose first transaction cannot open the database. The file stays. The second card replaces that crash by a message.

### A transaction that cannot start (issue #947)
| Card | Output | depends_on | Budget (prototype) |
|---|---|---|---|
| T2-CAP2-DB-BEGIN-PROBE | A debug probe makes a BEGIN fail on a lock and shows what the next writes of the same thread keep: a rollback, an exception and a commit | T2-CAP2-UI-REVIEW-FINISH, T5-BACKUP-FIRST-FILE | 120 (99) |
| T2-CAP2-DB-BEGIN-GUARD | `appDatabaseDriver` begins a transaction before it keeps it for the thread, so the next write after a failed BEGIN can be rolled back. The same probe gives CLEAN | T2-CAP2-DB-BEGIN-PROBE, T2-CAP2-UI-OPEN-FAILED, T5-RESTORE-COMPOSITION | 120 (115) |
| T2-CAP2-DB-LOST-WRITES | A new property and the receipt of a report run a BEGIN first, so they are not called saved when SQLite cannot store them (issue #1011) | T2-CAP2-DB-BEGIN-GUARD | 60 (27) |

Remove the guard with the first stable SQLDelight release after 2.4.1 that has pull request 6406. The run on a physical phone stays with the owner, so issues #907 and #947 stay open after both cards.

### Wave 2b open items
W1. Photo ingest. `CameraPhotoIngestPipeline` and `PhotoImportPipeline` take a `PhotoAssociationRecorder`, which needs the database, and an `activeAssetLookup` that reads it. `PhotoRun` covers the record step of a run photo and of a retake. It does not cover the path context, the reuse lookup, a room photo, or an item photo outside a run. Recommendation: one service card for that port, drafted with screen fix 3. T2-CAP2-SVC-PHOTO-PORT is that card. It runs after T2-CAP2-PUBLISH-SYNC (#704), which changes the same pipelines. The third set takes no photo, so the card is registered with the room photo.
W2. Property. T2-CAP2-SVC-PROPERTIES creates and lists properties. A tenancy still has no command; a service card for it waits for the owner. DESIGN.md calls the missing way to record a tenancy a blocking gap of the setup page. The question of 2026-12-24 is whether a rental may start a Routine inspection without one. Such an inspection can never become the baseline of an Exit inspection.
W3. Report import keeps `createInspection` (open item 8).
W4. `forProcess` keeps its `Ready` result, with its assembly and its database connection, for the life of the process. A card that retires the assembly for a restore, such as T5-BACKUP-IO or T5-PROPERTY-RESTORE-INTEGRATION, also replaces that result. The orphan cleanup of `PhotoCleanup` reads that database and deletes files without the gate; only its draft step writes, inside `gatedWrite`. So that card also stops the worker during a restore, for the file deletes and the reads.
W5. Issue #709, owner decisions of 2026-12-22. No service card changes for them. T2-CAP2-PAGE-RUN-STATUS and then T2-CAP2-PAGE-RUN-FLOW change `context/DESIGN.md` and add the page contract to section 6 of this plan. Both merge before a screen card of #706 is written. The code card T2-CAP2-UNDO-WINDOW-6S changes `DraftDiscard`, its tests and section 5.
   - Undo window: 6 s. No service card holds the length of the window, in code or in a test. `DraftDiscard.kt`, `DraftDiscardTest`, `DraftCleanupTest`, a comment of `DraftCreateTest` and section 5 of this plan hold 6 s since T2-CAP2-UNDO-WINDOW-6S. `context/DESIGN.md` holds 6 s since T2-CAP2-PAGE-RUN-STATUS. The service cards change none of these files, so the code card can run before, beside or after them. It merges before screen fix 5.
   - `Photo for` at setup: an editable value with the default preselected. `CaptureDefaultsStore.read` gives the default, and `Drafts.start` takes the value of the form. T2-CAP2-PAGE-RUN-STATUS states it, and screen fix 2 builds it.
   - Option A covers gaps 1 and 2, with no new core state. T2-CAP2-PAGE-RUN-STATUS states both, and screen fix 4 builds both.
   - Gap 1, status in the run: the last-shot panel offers each adverse status that core allows for the item. One tap stores the status, the camera keeps its target, and the run continues. The panel can store the status with `AppServices.roomSaver` and one `ItemAnswer`. `setItemStatus` replaces the note of the item with the note of the answer, so the panel passes the stored note. That read belongs to W9.
   - Gap 2, restart of the run: while core lists run items for the room, the dock of the capture screen also offers `Photograph {N} items`. The inspector restarts the run without a scroll. `AppServices.photoRun.items` of T2-CAP2-SVC-PHOTO-RUN gives the list, so no service is missing.
   - Gaps 3 to 5: T2-CAP2-PAGE-RUN-FLOW states them. Screen fix 4 builds `Skip`, which saves nothing, and the run start on the room photo panel. Screen fix 6 builds the `144dp` minimum of a compare pane.
W6. T2-CAP2-DB-JOURNAL-MODE (issue #710) pins the journal mode in one driver factory. After T2-CAP2-SVC-CLEANUP-DB only `AppComposition.compose(context)` constructs the driver in the main source set, and `PhotoOrphanCleanupWiringTest` checks that the worker names none. The factory then has one caller there, so that card depends on T2-CAP2-SVC-CLEANUP-DB.
W7. T2-CAP2-ITEM-DEF-LOOKUP (issue #705) changes the definition read of `PhotoRunSave`, `InspectionRepository.setItemStatus` and `ComparePanes`. The service cards change none of those files or their tests; they only call the three. That card forbids a change to the parameters, writes or failures of the three, so the two sets merge in any order.
W8. Open cards allow directories that hold files of these cards. T5-BACKUP-IO and T5-PROPERTY-RESTORE-INTEGRATION allow both composition packages, and T6-TEMPLATES-REST the test one. T2-GHOST-EDGE-OVERLAY allows `android/app/src/debug/`, where T2-CAP2-SVC-HISTORY-PORT changes the probe. T2-CAPTURE-UI allows `app/feature/`, where T2-CAP2-SVC-DEFAULTS adds the store. T7-SMOKE-POLISH allows `android/core/src/` and `android/app/src/main/`. T5-OPERATION-EVENT-STORE allows `android/core/build.gradle.kts`, where T2-CAP2-SVC-CLEANUP-DB adds one test input. None of these cards can start now: T2-GHOST-EDGE-OVERLAY and T5-OPERATION-EVENT-STORE are on orch hold, and each other one waits on a dependency. T2-CAP2-PUBLISH-SYNC can start. It changes `android/core/build.gradle.kts` and `PhotoOrphanCleanupWiringTest.kt`, as T2-CAP2-SVC-CLEANUP-DB does, so those two run one at a time. Their prototypes change different lines and merge with no conflict. In each pair the card that merges second takes master first.
W9. Screen reads. Screens 2 and 3 need reads that no group gives: the inspections to resume, the rooms and items of an inspection, the saved ratings, notes and photos of a room, the save progress and the missing evidence. `DraftStart.Started` returns only the inspection id, `RoomSaver` only writes, and `PhotoRun.items` needs a room instance id. Recommendation: one read service card for each of screens 2 and 3, drafted with that screen card, each at most 120 lines, through `AppServices`. T2-CAP2-SVC-CAPTURE-READ covers screens 2 and 3 in one read, except the photos of an item, which the photo tile card adds.
W10. Revert order. The owner limit says that a split fix is tested and reverted alone. Each card has its own tests and DoD. A card that a later card of its chain extends cannot be reverted alone after that card merges: T2-CAP2-SVC-DRAFT-DISCARD extends `Drafts.kt`, T2-CAP2-SVC-PHOTO-RUN extends `PhotoRun.kt`, T2-CAP2-SVC-DRAFT-CLEANUP extends `PhotoCleanup.kt` and `PhotoCleanupTest.kt`, and the serial cards add adjacent lines to `AppComposition.kt` and `AppCompositionTest.kt`. Then the later cards revert first. The owner accepted the eleven-card split and this limit on 2026-12-22 (comment on #703).

## Risks
- The session reads "yes please" and "A B C" as stated in section 1. If the owner meant otherwise, the owner amends the cards before a run starts. Each page-contract card of wave 2a asks the owner its own questions and stops without the owner's words. T2-CAP2-PAGE-COMPARE, T2-CAP2-PAGE-DRAFT and T2-CAP2-PAGE-DEFAULTS then mark their proposed details of section 1 as confirmed in the requirements file. The stage order A, B, C and its gates stay a proposed detail.
- U1 increases the required photo evidence. The count depends on the repeatable room instances and on the applicable items, and 92 is not an upper bound. Capture time and storage rise with it. The setting of U1 restores the earlier rule, and wave 4 measures the time.
- T2-CAP2-RULINGS and T2-LOOK2-TYPE-DOC change different lines of `docs/UI-UX-ELEMENTS.md`. The card that merges second takes master first.
- `EVERY_RATED_ITEM` has no caller until T2-CAP2-POLICY-STORE stores the policy and finalize reads it. Until wave 2b passes the default, every caller keeps `ADVERSE_ONLY`, and the requirements file is ahead of the app.
- Between wave 1 and wave 2a, `context/DESIGN.md` still states the adverse-only photo marks and the split screen as a fallback. The page-contract cards of wave 2a remove the difference.
- After wave 2a, `context/DESIGN.md` names core operations that do not exist: an item photo attached before a rating exists, the save command of the photo run, the replace command, the run-item query, the compare queries, draft discard and restore, and the defaults store. Until wave 3 supplies them, the page contracts are ahead of `:core`.
- Schema v7 is a version change of a frozen contract. A wrong migration damages stored inspections. The migration test copies the v6 snapshot with a photo row, and `verifyMainMyInspectionDatabaseMigration` compares the migrated and the fresh schema.
- Three readers change the room-photo rule. A v6 photo has `item_stable_id` NULL, so no stored result and no `data_hash` changes. Only rows that wave 3 writes reach the new branch.
- The Undo window lives in memory. A process death inside the window ends it, as the page contract states, and the draft stays discarded. A second discard inside the window ends the first one in the same way.
- Each frozen card starts a headless `claude -p` in step 3. The step-3 script of T2-CAP2-SCHEMA-V7 keeps the restore of T2-CAP2-REPORT-LIST on every exit path, and each DoD checks the baseline. A target with another blob at the start stops the run.
- The page contracts differ from prototype v3 in named points: no Reports tab, seven default settings where the prototype shows twelve, the item card buttons `OK` and `Needs attention`, and a last-shot panel without `Good`. A filled photo tile opens the preview where the prototype retakes. The shutter rates an item only in a photo run. Compare is offered for an Ingoing inspection when core lists an earlier inspection. Each card asks the owner about its own points.
- The five page-contract cards change `context/DESIGN.md` one after the other. A card of another plan that changes the same lines merges first or waits; `T4-DESIGN-PAIR-USAGE-DUTIES` is the one open card that lists the file.
- The force adds one synchronous device write for each staged photo. It runs on the caller's thread. Wave 2b must place ingest off the main thread, and wave 4 measures the shutter-to-next time against the 1 s target.
- A force of the file content does not make the later rename durable. Until T2-CAP2-PUBLISH-SYNC (issue #704) merges, no directory sync follows publication before the photo row commits.
- That card orders each photo row after the directory sync returns. What the sync guarantees after a power cut depends on the device storage (owner comment on #704).
- T2-CAP2-PUBLISH-SYNC adds one directory sync for each new photo on the ingest thread. T2-CAP2-PUBLISH-SYNC-TIMING, registered with the wave 2b card that connects the photo-run shutter to `CameraPhotoIngestPipeline.ingest`, has the owner measure the shutter-to-next time with and without that sync on the owner's test phone.
- The Undo window of the one `DraftDiscard` is timed on `System.nanoTime`, which does not advance while an Android phone is in deep sleep. A window that spans a deep sleep stays open longer than 6 s of wall time.
- `AppComposition` is an object, so its kept composition is shared by all tests of one JVM. Only `AppCompositionTest` calls `forProcess`, and it passes its own compose function.
- With T2-CAP2-SVC-CLEANUP-DB the cleanup worker composes when no screen has composed yet. Startup recovery and template bootstrap then run in the worker. The one connection stays open for the life of the process. In the main source set only `forProcess` calls `compose(context)`; a later card that calls it directly opens a second connection.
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
- Wave 2b service prototype of 2026-12-22 and 2026-12-23 on 5ec6c51d, in a scratch worktree, stacked in depends_on order. For each card a compile RED exits 1: its tests on its base, without its new code. For each card a behavioural RED exits 1 on named assertions: its new code stubbed to the old logic or a wrong value. Round 2 ran these at the commit of each card; round 3 ran those of the three fix-5 cards on their base with only the new API stubbed; round 4 ran those of the four fix-5 cards after the round-3 changes. Each DoD exits 0 at the commit of its card. At the head, `:core:check` and every unit test of `:app` exit 0. Each named mutant fails a named test. Codex gpt-6.3-astra reviewed the cards and this revision in five rounds. The limit is three; the owner comment of 2026-12-22 on #703 names round 4 as still to run, and the orchestrator allowed one confirm round after it. Round 1 agreed on none. Round 2 agreed on seven cards and the supersede. Round 3 agreed on seven cards and the supersede, and asked for changes to the three fix-5 cards and this plan. On f2d04314 the `android/` tree equals that of 5ec6c51d, so these runs hold there. The DoD of T2-CAP2-SVC-DRAFT-START, T2-CAP2-SVC-DRAFT-DISCARD and T2-CAP2-SVC-CLEANUP-DB ran again on f2d04314 after their text changed, and exits 0. The DoD of T2-CAP2-SVC-CLEANUP-DB also exits 0 with the prototype of T2-CAP2-PUBLISH-SYNC applied. Round 4 agreed on every card but T2-CAP2-SVC-CLEANUP-READY, and on the time of the supersede. It asked for a test that only the database of the composition can satisfy, and for gap 2 of issue #709 in W5. After that change the DoD, both REDs and three mutants of T2-CAP2-SVC-CLEANUP-READY, the DoD of T2-CAP2-SVC-CLEANUP-DB and every unit test of `:app` at the head ran again on f2d04314, with the expected results. Round 5 agreed on T2-CAP2-SVC-CLEANUP-READY and this plan, with no required change. So the eleven cards, this plan and the time of the supersede are agreed. The record is `_local/orch-2026-12-19/issue-703/` on the owner's machine.
- Journal mode prototype of 2026-12-23 on 637da3fd, stacked on the prototypes of T2-CAP2-SVC-CLEANUP-READY and T2-CAP2-SVC-CLEANUP-DB: two RED runs exit 1, the DoD exits 0, and each of the six mutants fails a named test.

## 10. After merge
none this version (development-only target)
