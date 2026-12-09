---
slug: media-access-boundary
title: Split of T2-MEDIA-ACCESS-BOUNDARY into eight loop cards
spec: specs/android-module-boundaries.md
size: T2
status: draft
created: 2026-12-09T00:00:00Z
---

# Plan: Split of T2-MEDIA-ACCESS-BOUNDARY into eight loop cards (from specs/android-module-boundaries.md)

## 1. Goal and boundaries
Goal: deliver the media access boundary of `T2-MEDIA-ACCESS-BOUNDARY` as eight cards.
Each card changes at most 150 lines, with at least 25% headroom over a measured sketch, and runs through the aidlc loop.
The design source is `specs/android-module-boundaries.md`, the media bullet and reuse items 1 and 3.
The cards hold the requirements, acceptance and DoD.
In scope: shared path segment guard, owner check of the photo compensation, no-follow compensation, shared reuse decision with a no-follow probe, camera and import hash identity, no-follow resolve and the compiled-class surface check, publish and rollback proof in real directories, symbolic link proof with no skips.
Cut: `EvidenceCommands` itself (T2-CAPTURE-UI builds it), audio and bulk import, the frozen canonical and backup hash code, SafeLog changes, a device run of the pipelines.
Success: every old acceptance clause is owned by exactly one new card, and all eight cards merge.

## 2. Minimal acceptable loop
T2-MEDIA-DISCARD-OWNER and T2-MEDIA-OWNED-DISCARD together stop the photo compensation from deleting a file of another property.

## 3. Tech stack
none this version

## 4. Directory structure
none this version

## 4.5 Module design
- `:core` `nz.myinspection.core.media`: an internal `PathSegments` guard that `MediaPaths` and `PdfArtifactPaths` share; `PhotoAssociationRecorder` checks the owner property before it calls the compensation.
- `:app` `nz.myinspection.app.media`: `MediaFileStore` resolves no path through an alias, keeps every path, copy, probe and delete function internal, and only classes of this package reference it. `planPhotoAsset` is the one reuse decision of both pipelines; `PhotoImportPipeline.copySourceAndHash` is the one import identity.

## 5. Data model and state machine
none this version

## 6. Contracts and core interfaces
No card changes a `.sq` or `.sqm` file, `NoFollowLeafDeletion`, `PendingPhotoLease`, `PhotoIngest` or `VerifiedAssetWorkflow`.
`MediaPaths.isPhotoRelPathForProperty` is the ownership check, in `:core`. `NoFollowLeafDeletion` is the no-follow check.
The signature of `MediaFileStore.discardIn(root)` does not change, so no call site passes a property id.

## Files that change
- plans/media-access-boundary.md (new)
- specs/tasks/T2-MEDIA-PATH-SEGMENTS.md
- specs/tasks/T2-MEDIA-DISCARD-OWNER.md
- specs/tasks/T2-MEDIA-OWNED-DISCARD.md
- specs/tasks/T2-MEDIA-REUSE-PROBE.md
- specs/tasks/T2-MEDIA-HASH-IDENTITY.md
- specs/tasks/T2-MEDIA-STORE-SURFACE.md
- specs/tasks/T2-MEDIA-PUBLISH-PROOF.md
- specs/tasks/T2-MEDIA-SYMLINK-PROOF.md
- specs/tasks/T2-MEDIA-ACCESS-BOUNDARY.md (registration commit: superseded_by T2-MEDIA-SYMLINK-PROOF)
- specs/tasks/T2-CAPTURE-UI.md, T2-BULK-PHOTO-ASSIGNMENT.md, T2-AUDIO-EVIDENCE.md (registration commit: depends_on moves to T2-MEDIA-SYMLINK-PROOF)

## Order of work
The numbered order is a suggested schedule; depends_on in section 7 is binding.
1. The registration commit adds the eight cards, marks the old card superseded and moves the three downstream depends_on entries.
2. T2-MEDIA-PATH-SEGMENTS, T2-MEDIA-DISCARD-OWNER and T2-MEDIA-OWNED-DISCARD, in parallel.
3. T2-MEDIA-REUSE-PROBE and T2-MEDIA-PUBLISH-PROOF, in parallel.
4. T2-MEDIA-HASH-IDENTITY and T2-MEDIA-STORE-SURFACE, in parallel.
5. T2-MEDIA-SYMLINK-PROOF, after all seven, on a host whose JVM can create file symbolic links.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Freeze point |
|---|---|---|---|---|---|
| T2-MEDIA-PATH-SEGMENTS | MUST | shared segment guard, one matrix for both path objects | - | W1 | - |
| T2-MEDIA-DISCARD-OWNER | MUST | recorder discards only a path of the target room's property | - | W1 | - |
| T2-MEDIA-OWNED-DISCARD | MUST | compensation deletes only a regular photo file, no-follow; test helper | - | W1 | yes |
| T2-MEDIA-REUSE-PROBE | MUST | one reuse decision for both pipelines with a no-follow probe | T2-MEDIA-OWNED-DISCARD | W2 | yes |
| T2-MEDIA-PUBLISH-PROOF | MUST | repeated publish, rollback and referenced file in real directories | T2-MEDIA-OWNED-DISCARD, T2-MEDIA-DISCARD-OWNER | W2 | - |
| T2-MEDIA-HASH-IDENTITY | MUST | camera and import identity with literal oracles | T2-MEDIA-REUSE-PROBE | W3 | - |
| T2-MEDIA-STORE-SURFACE | MUST | no-follow resolve; compiled-class surface and wiring check | T2-MEDIA-REUSE-PROBE | W3 | - |
| T2-MEDIA-SYMLINK-PROOF | MUST | symbolic link negatives with zero skipped media tests | all seven above | - | - |

Acceptance mapping from the old card (old item, clause -> new card item):
- A1 another property cannot be deleted, at the domain owner -> T2-MEDIA-DISCARD-OWNER A1, A2.
- A1 unverified reference, traversal, stale target and parent alias cannot delete -> T2-MEDIA-OWNED-DISCARD A1, A2, A3.
- A1 the same clauses for reading a reuse target -> T2-MEDIA-REUSE-PROBE A1, A2, A3.
- A1 a write cannot reach another property through an alias -> T2-MEDIA-STORE-SURFACE A1, A2.
- A1 a public business interface cannot call discardIn, and the pipeline wiring of the probe -> T2-MEDIA-STORE-SURFACE A3.
- A2 repeated publish -> T2-MEDIA-PUBLISH-PROOF A1, A2; rollback -> A3; referenced file protection -> A4.
- A2 symbolic link protection, run on a supporting target, a skip does not satisfy the DoD -> T2-MEDIA-SYMLINK-PROOF A1, A2, A3.
- Old dod_assert: lease and no-follow kept -> T2-MEDIA-SYMLINK-PROOF A4; a deletion without the no-follow guard fails a negative -> T2-MEDIA-OWNED-DISCARD A3 (the other cards name it only as a mutant).
- A3 camera and import use VerifiedAssetWorkflow -> T2-MEDIA-HASH-IDENTITY A4; independent oracle -> A1, A2; the same source at a different quality keeps the import identity -> A3.
- A3 one legal and illegal matrix before and after the extraction -> T2-MEDIA-PATH-SEGMENTS A1, A2, A4; each namespace keeps its own rule (R3) -> A3.

## Risks
- The loop host cannot create file symbolic links (Developer Mode off, no SeCreateSymbolicLinkPrivilege). T2-MEDIA-SYMLINK-PROOF cannot pass its DoD there until the owner gives the JVM that right. The other seven cards do not need it: directory aliases use a junction, which needs no privilege.
- `internal` in `:app` does not hide a member from screens in `:app`. T2-MEDIA-STORE-SURFACE therefore checks the compiled classes of `:app`.
- The pipelines need Android `Bitmap` and a database at run time, so no JVM test runs them whole. Their shared steps move into helpers that JVM tests run, and the compiled-class check shows both pipelines call the reuse helper. That `ingest` calls `copySourceAndHash` stays a source fact until the device run of T2-CAPTURE-UI.
- `PdfArtifactPaths.kt` is in the report package that the held card T3-PDF-TEXT-METRICS-OPS tests. The files are disjoint; the matrix test is under `core/media`.
- `PhotoStreamingWiringTest` and `PhotoOrphanCleanupWiringTest` read the pipeline sources as text. The cards that edit the pipelines keep the strings they assert.

## Proof
- Each card runs its declared DoD and records its specified RED evidence.
- T2-MEDIA-SYMLINK-PROOF records zero skipped tests in the media test results of its DoD run.

## 10. After merge
none this version (development-only target)
