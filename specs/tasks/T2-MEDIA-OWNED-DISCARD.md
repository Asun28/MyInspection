---
id: T2-MEDIA-OWNED-DISCARD
title: The photo compensation deletes only a regular file at a photo path, through parents that are real directories
status: merged
depends_on: []
parallelizable_with: [T2-MEDIA-PATH-SEGMENTS, T2-MEDIA-DISCARD-OWNER]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/MediaFileStore.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/MediaTestDirs.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/MediaOwnedDiscardTest.kt
  - specs/tasks/T2-MEDIA-OWNED-DISCARD.md
plan_ref: plans/media-access-boundary.md
requirements:
  - R1. WHEN PhotoAssociationRecorder runs the compensation that MediaFileStore.discardIn returns, the compensation shall delete only a regular file whose path MediaPaths.isPhotoRelPathShape accepts, and shall delete it through NoFollowLeafDeletion.
  - R2. IF the path has a traversal segment, is not photo-shaped, names a directory, leaves the root, or reaches its leaf through a parent alias, THEN the compensation shall delete nothing and shall return false.
  - R3. IF the target is already absent, THEN the compensation shall return true.
forbid:
  - A change to discardIn's parameters or to any call site (the property check is in T2-MEDIA-DISCARD-OWNER)
  - Any change to core sources or NoFollowLeafDeletion
non_goals:
  - File symbolic links, which need a privilege this host does not hold (T2-MEDIA-SYMLINK-PROOF)
  - The visibility of the other MediaFileStore functions (T2-MEDIA-STORE-SURFACE)
acceptance:
  - "A1 [R1, R2] MediaOwnedDiscardTest in a real temporary directory - discardIn(root) returns false for a path with a .. segment into another property, for a directory with a photo name, for a path outside the photo shape and for a path outside the root; each entry is unchanged afterwards (dod). Old A1, clause - an unverified reference and a traversal cannot delete."
  - "A2 [R1, R3] discardIn(root) deletes a regular photo file and returns true; a second call on the now absent path returns true (dod). Old A1, clause - a stale target."
  - "A3 [R2] The parent photos/own/i is a directory alias (a junction on Windows, which needs no privilege; a symbolic link where the host allows one) to photos/other/i; discardIn(root) returns false for photos/own/i/p.jpg and the file of the other property keeps its bytes. If no alias can be created the test fails; it never skips (dod). Old A1, clause - another property through an alias. Old dod_assert, clause - a deletion without the no-follow guard fails a negative (this card owns that negative)."
  - "A4 MediaTestDirs, the shared helper of the app media tests (temporary root, file writer, directory alias that fails instead of skipping, the two property ids), is used by this test and by the later app media cards."
  - "A5 RED first - on base the DoD exits 1 because no test matches MediaOwnedDiscardTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.media.MediaOwnedDiscardTest"
dod_exit: 0
dod_assert: MediaOwnedDiscardTest passes - the compensation refuses a traversal, a directory, an unshaped path, a path outside the root and a parent alias with every entry unchanged, deletes a regular photo file, and treats an absent file as discarded. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 135
hygiene: R4 mutants, each must fail a named test - restore the old body deleteIfPresent(resolve(root, relPath)) (A1 traversal row, A3); keep the shape check and call deleteIfPresent(resolve(root, relPath)) in place of NoFollowLeafDeletion.delete (A3, the no-follow negative); drop the shape check (A1 unshaped row)
doc_sync: TASK-BOARD row
---

# T2-MEDIA-OWNED-DISCARD

## Deliverable
`MediaFileStore.discardIn(root)` becomes internal and returns a `NewAssetDiscard` that deletes only when
`MediaPaths.isPhotoRelPathShape(relPath)` holds, and then only through `NoFollowLeafDeletion.delete(root, relPath)`.
New test helper `MediaTestDirs` and test class `MediaOwnedDiscardTest` under `app/src/test/.../app/media/`.

## Why
One of eight cards split from `T2-MEDIA-ACCESS-BOUNDARY` on 2026-12-09 (plan `plans/media-access-boundary.md`).
On base the compensation is `deleteIfPresent(resolve(root, relPath))` (MediaFileStore.kt:76). `resolve` follows links
with `canonicalFile` and checks only that the result is inside the root, so a junction from one property's directory
to another's lets the compensation delete the other property's file. The current callers pass derived paths, so the
card does not claim an exploit; it closes the wide file API that the spec names as a risk.

## Design notes
- `NoFollowLeafDeletion` already rejects a junction parent on Windows: Java reports a junction as a directory with
  `isOther()` true, and `isPlainDirectory` refuses it. `NoFollowLeafDeletionTest` uses the same junction fallback and
  ran 7 of 7 tests with no skip on this host on 2026-12-09.
- A false return makes `PhotoAssociationRecorder` report `orphanedFileRemains = true`; that contract is unchanged.
- The signature of discardIn does not change, so no call site changes. The property check is in the core recorder
  (T2-MEDIA-DISCARD-OWNER), where a database test decides it.
- The helper deletes aliases before it deletes the temporary root, so cleanup never walks into an alias target.
- New comments and messages are in English.

## Size estimate
Measured sketch: `MediaFileStore.kt` 9 added and 2 deleted (`git diff --numstat` on a scratch copy);
`MediaTestDirs.kt` 35 lines; `MediaOwnedDiscardTest.kt` 51 lines. Attempt evidence about 10. Total about 107; budget
135. The card text is registered on base before the run, so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.media.MediaOwnedDiscardTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
`MediaFileStore.discardIn(root)` is now internal. Its compensation deletes only a regular file at a photo-shaped path, through `NoFollowLeafDeletion`.
### Why / Intent
The old compensation resolved the path with `canonicalFile` and checked only the root. A junction from one property directory to another let it delete the other property's file.
### How / Behaviour
The compensation returns false and deletes nothing when `MediaPaths.isPhotoRelPathShape` rejects the path. Otherwise `NoFollowLeafDeletion.delete(root, relPath)` decides. It refuses a directory, a path outside the root and a parent alias. An absent file returns true.
### System impact
The signature of `discardIn` does not change, so no call site changes. A false return still makes `PhotoAssociationRecorder` report `orphanedFileRemains = true`. No core source changes.
### Security
A traversal, an unshaped path, a directory or a parent alias can no longer make the compensation delete a file of another property.
### Tests and review
`MediaOwnedDiscardTest` runs three tests in real temporary directories. The parent alias is a Windows junction, and the helper fails instead of skipping. Three hand mutants each fail a named test. R3 review is by Codex.
### Risk
Low. Current callers pass derived photo paths, which the new check accepts.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T2-MEDIA-OWNED-DISCARD.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `refuses a traversal, a photo-named directory, an unshaped path and a path outside the root`: rows `photos/own/../other/i/p.jpg`, `photos/own/i/d.jpg` (a directory), `notes/p.txt` and `../outside/p.jpg` each return false; the other photo, the directory, the note and the outside file are unchanged | pass |
| A2 | `deletes a regular photo file and treats the absent file as discarded`: the first call returns true and the file is gone; the second call on the absent path returns true | pass |
| A3 | `refuses a photo path whose parent is an alias of another property`: `photos/own/i` is a junction to `photos/other/i` (this host cannot create a symbolic link); the call returns false and the other file keeps the bytes `other`. The DoD run reports `tests="3" skipped="0"` | pass |
| A4 | `MediaTestDirs` gives the temporary root, `write`, `alias` (a symbolic link, else a junction, else a failed check, never a skip) and `OWN_PROPERTY`/`OTHER_PROPERTY`; `MediaOwnedDiscardTest` uses it in all three tests | pass |
| A5 | RED on base cc2fa8b8: DoD exit 1, `No tests found for given includes: [nz.myinspection.app.media.MediaOwnedDiscardTest](--tests filter)`. Test commit b2e3ba01 on the old body: DoD exit 1, `3 tests completed, 2 failed`; A1 found `{traversal=true, photo-named directory=true, unshaped path=true}` and A3 `Expected value to be false` | pass |
| Guards | Each mutant ran alone under the DoD; the restored file has the candidate SHA-256 20e054dc. Old body `deleteIfPresent(resolve(root, relPath))`: A1 found `{traversal=true, photo-named directory=true, unshaped path=true}`, A3 fails. Shape check kept with `deleteIfPresent(resolve(root, relPath))` in place of `NoFollowLeafDeletion.delete`: A3 fails, A1 found `photo-named directory=true`. Shape check dropped: A1 found `{traversal=true, unshaped path=true}` | pass |
