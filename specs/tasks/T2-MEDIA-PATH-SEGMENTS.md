---
id: T2-MEDIA-PATH-SEGMENTS
title: MediaPaths and PdfArtifactPaths share one internal segment guard, proved by one legal and illegal matrix before and after the extraction
status: merged
depends_on: []
parallelizable_with: [T2-MEDIA-DISCARD-OWNER, T2-MEDIA-OWNED-DISCARD]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/media/PathSegments.kt
  - android/core/src/main/kotlin/nz/myinspection/core/media/MediaPaths.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/pdf/PdfArtifactPaths.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PathSegmentMatrixTest.kt
  - specs/tasks/T2-MEDIA-PATH-SEGMENTS.md
plan_ref: plans/media-access-boundary.md
requirements:
  - R1. MediaPaths and PdfArtifactPaths shall accept and refuse a path segment by one shared internal guard.
  - R2. WHEN the shared guard replaces the two private guards, each derivation and recognition function shall give the same result for every segment of one legal and illegal matrix as before.
  - R3. Each path object shall keep its own namespace pattern, and MediaPaths shall keep its property rule.
forbid:
  - A change to the photo or report path layout, to a regex, or to a public signature
  - Moving a namespace pattern or the property rule into the shared guard
  - Any edit under core/src/test/kotlin/nz/myinspection/core/report/ (T3-PDF-TEXT-METRICS-OPS tests that package)
non_goals:
  - Other path derivations (backup, export staging)
  - Changes to MediaPathsTest or PdfArtifactPathsTest; they stay as they are and still pass
acceptance:
  - "A1 [R2] PathSegmentMatrixTest - for each legal segment (prop-1, a UUIDv7, a.b, ..., a b), photoRelPath accepts it in all three slots and both photo recognisers accept the result; for each illegal segment (empty, space, tab, ., .., a/b, a backslash b, /, backslash), photoRelPath throws IllegalArgumentException in each slot, both photo recognisers refuse a photo path that carries it in any of the three slots, and isPhotoRelPathForProperty refuses it as the owner (dod). Old A3, clause - one matrix for the photo paths."
  - "A2 [R2] For the same matrix, reportRelPath accepts each legal segment in both slots and isReportRelPathShape accepts the result; reportRelPath throws for each illegal segment in each slot, and isReportRelPathShape refuses a report path that carries it in either slot (dod). Old A3, clause - one matrix for the report paths."
  - "A3 [R3] A photo path is not a report path and a report path is not a photo path; a photo path of property p is not owned by property q (dod). Old R3, clause - each namespace keeps its own rule."
  - "A4 [R1, R2] Before-and-after proof - the matrix test references only public functions and is committed first; the DoD passes on the unextracted sources; after the extraction the same DoD passes again; both runs are in Attempt evidence."
  - "A5 RED first - on base the DoD exits 1 because no test matches PathSegmentMatrixTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PathSegmentMatrixTest"
dod_exit: 0
dod_assert: PathSegmentMatrixTest passes - one legal and illegal segment matrix gives the same verdict in every slot of photo and report derivation and recognition, and each object keeps its own namespace and the photo property rule. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 135
hygiene: R4 mutants on the extracted guard, each must fail a named test - drop the backslash clause (A1, A2); drop the single-dot clause (A1, A2); use isNotEmpty in place of isNotBlank (A1, A2 through the space and tab rows); make MediaPaths.isPhotoRelPathForProperty skip the property comparison (A3)
doc_sync: TASK-BOARD row
---

# T2-MEDIA-PATH-SEGMENTS

## Deliverable
An internal `PathSegments` object in `nz.myinspection.core.media` with `isSafe(value)` and `requireSafe(name, value)`.
`MediaPaths` and `PdfArtifactPaths` delegate their two private functions to it. The new `PathSegmentMatrixTest`
runs one legal and illegal matrix through the public functions of both objects.

## Why
One of eight cards split from `T2-MEDIA-ACCESS-BOUNDARY` on 2026-12-09 (plan `plans/media-access-boundary.md`).
The two objects hold the same five-clause segment guard twice (MediaPaths.kt:38-43, PdfArtifactPaths.kt:55-60).
Reuse item 3 of `specs/android-module-boundaries.md` allows one internal guard and keeps each namespace and the
property rule separate.

## Design notes
- The matrix test calls only public functions, so it compiles and passes on the unextracted sources. That is the
  "before" run of A4. The test does not reference `PathSegments`.
- The test file is under `core/media`, so this card edits no file under `core/src/test/.../core/report/`.
  `PdfArtifactPathsTest` runs unchanged in the report suite of T3-PDF-TEXT-METRICS-OPS and must stay green.
- New comments and messages are in English.

## Size estimate
Measured sketch (`git diff --numstat` on scratch copies): `MediaPaths.kt` 2 added and 5 deleted; `PdfArtifactPaths.kt`
3 and 5; new `PathSegments.kt` 14; `PathSegmentMatrixTest.kt` 65. Attempt evidence (RED, before and after, four
mutants) about 10. Total about 104; budget 135. The card text is registered on base before the run, so only its
evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PathSegmentMatrixTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
New internal `PathSegments` object in `nz.myinspection.core.media` holds the path segment guard. `MediaPaths` and `PdfArtifactPaths` delegate their private guards to it.
### Why / Intent
The two objects held the same five-clause guard twice. One copy cannot drift from the other. This is card 1 of 8 from `T2-MEDIA-ACCESS-BOUNDARY`.
### How / Behaviour
`isSafe` refuses a blank segment, a `/` or `\` in it, `.` and `..`. Each object keeps its own namespace pattern. `MediaPaths` keeps its property rule. No public signature, path layout or regex changes.
### System impact
No behaviour changes for any caller. No database, `:app` or report test file changes.
### Security
The guard still keeps separators and traversal segments out of every photo and report path.
### Tests and review
`PathSegmentMatrixTest` runs one legal and illegal matrix through the public functions of both objects. It passed before and after the extraction. Four hand mutants each fail a named test. R3 review is by Codex.
### Risk
Low. The change moves code. `MediaPathsTest` and `PdfArtifactPathsTest` stay unchanged and pass.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T2-MEDIA-PATH-SEGMENTS.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `a legal segment derives a photo path in every slot that both photo recognisers accept`; `an illegal segment is refused by photo derivation and both photo recognisers in every slot`; `an illegal segment is refused as the owner of a photo path` | pass |
| A2 | `a legal segment derives a report path in both slots that the report recogniser accepts`; `an illegal segment is refused by report derivation and recognition in both slots` | pass |
| A3 | `each namespace keeps its own pattern and a photo path keeps its owner property` | pass |
| A4 | Before: test commit b3192334 on the unextracted sources, DoD exit 0, 6 tests, 0 failures. After: extraction commit f01bf778, DoD exit 0, 6 tests, 0 failures. `MediaPathsTest` (9) and `PdfArtifactPathsTest` (5) also pass unchanged on f01bf778 | pass |
| A5 | RED on base cb4121e6: DoD exit 1, `No tests found for given includes: [nz.myinspection.core.media.PathSegmentMatrixTest](--tests filter)` | pass |
| Guards | Each mutant ran alone under the DoD, then the file was restored. Drop the backslash clause, drop the single-dot clause, `isNotEmpty` for `isNotBlank`: each exit 1, the three illegal-segment tests of A1 and A2 fail. `isPhotoRelPathForProperty` without the property comparison: exit 1, the A3 test fails. Equivalent: the `isSafeSegment(propertyId)` clause of `isPhotoRelPathForProperty`; the owner must equal group 1, which the guard already checks | pass |
