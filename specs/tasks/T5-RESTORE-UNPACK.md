---
id: T5-RESTORE-UNPACK
title: unpackFullBackup checks an archive and unpacks it into a staging folder, or leaves nothing there and says why
status: todo
depends_on: [T5-STAGING-FOLDER]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/RestorePackage.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RestorePackageTest.kt
  - specs/tasks/T5-RESTORE-UNPACK.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. WHEN an archive of scope full passes every check of BackupReader, unpackFullBackup shall return Ready with the manifest, the database file and the media folder, all inside the staging folder.
  - R2. IF the password is not accepted, the archive is damaged, is no format v1 package or cannot be read, or a file cannot be written, THEN unpackFullBackup shall return Refused with the reason for that case.
  - R3. IF the scope of the archive is not full, THEN unpackFullBackup shall return NOT_A_FULL_BACKUP before it writes a file.
  - R4. IF the manifest names more than 588,674 files, THEN unpackFullBackup shall return TOO_MANY_FILES before it writes a file.
  - R5. IF the files of the manifest, each with 4096 bytes added, do not fit beside a spare space of 512 MiB or, if larger, a tenth of the free space, THEN unpackFullBackup shall return LOW_STORAGE before it writes a file.
  - R6. IF a file does not fit beside the spare space when its turn comes, THEN unpackFullBackup shall return LOW_STORAGE before it opens that file.
  - R7. IF it does not return Ready, THEN unpackFullBackup shall delete the staging folder, also after a failure that it throws, and Refused says in filesStay whether something could not be deleted.
  - R8. IF two names of the archive lead to one file on this file system, THEN unpackFullBackup shall refuse the archive with WRITE_FAILED and not write the second file.
  - R9. WHEN it accepts an archive, unpackFullBackup shall force each file and then each folder to the disk, an inner folder first.
forbid:
  - A change to a frozen path, core/backup/format included
  - A read or a write of the live database or the live media folder
non_goals:
  - "The check of the unpacked database, the confirmation of the user and the replacement of the live data: later cards of plans/backup-restore.md"
  - "A guarantee of free space. Another app can use the space during the run. Then a write fails, and the result is WRITE_FAILED."
  - "The words on the page: the Restore page card of plans/backup-restore.md"
  - "A package for one property. Format v2 gets its own cards."
acceptance:
  - "A1 [R1][R9] RestorePackageTest - an archive with a photo is unpacked over the files of an earlier run. Only its two files are there with their bytes, Ready names the database file and the media folder, and the folders are synced from the inner one to the outer one. While it runs, a second claim of the folder gets null (dod)."
  - "A2 [R1] In the same test an archive without a photo gives an empty media folder (dod)."
  - "A3 [R2][R7] RestorePackageTest - a wrong password, a changed header, a text file, a source that fails, an archive without its last byte and a failed sync each give their reason. A failure that is no IOException is thrown to the caller. The folder is gone each time (dod)."
  - "A4 [R3][R4][R5] In the same test a property package, one file too many and too little space are refused. The test sees each file that is deleted, and it sees none of the archive (dod)."
  - "A5 [R5] In the same test two files of 4 bytes are refused with 8199 bytes beside the 512 MiB and with no free space, and accepted with 8200. A manifest that fits beside 512 MiB but not beside a tenth of the free space is refused (dod)."
  - "A6 [R6] In the same test the free space falls after the first file. The second file is not written, and the first one is deleted (dod)."
  - "A7 [R7] In the same test the database file cannot be deleted after a failed sync. The result is WRITE_FAILED with filesStay true (dod)."
  - "A8 [R4] In the same test the limit equals the size limit of a manifest divided by its shortest entry, which the real manifest code writes (dod)."
  - "A9 [R9] Each file is synced before its folder, and a folder that cannot be listed is a failure (reviewer-verified against the diff)."
  - "A10 [R8] In the same test an archive holds audio/A and audio/a. On a file system that ignores case the result is WRITE_FAILED and no file stays. On one that does not, the result is Ready and both files have their own bytes (dod)."
  - "A11 RED first - the test commit holds an unpackFullBackup that always returns Refused with WRITE_FAILED and filesStay true. The DoD exits 1, and both tests of RestorePackageTest fail on their assertions. Attempt evidence holds the exit code and the failed tests."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.RestorePackageTest"
dod_exit: 0
dod_assert: RestorePackageTest passes with archives of the real writer - a full archive is unpacked and synced, each refusal has its own reason and leaves no file, and a file that stays is reported. With the stub of A11 it exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a property package is taken, or is refused only after its files are written (A4); no file limit, or a limit one too low (A4, A1); no space check before the first file (A4); no space check at a file (A6); the spare space is not kept (A5); the added 4096 bytes are left out (A5); the spare space is only 512 MiB (A5); no media folder without a photo (A2); an outer folder is synced first, or no folder is synced (A1, A3); a wrong password or a lost source reads as damage (A3); a refusal keeps the files (A3); files that stay are not reported (A7); the limit is one lower or one higher than the format can hold (A8); a second name of one file replaces it (A10, only on a file system that ignores case); another file is given as the database (A1)
doc_sync: None after merge.
---

# T5-RESTORE-UNPACK

## Deliverable
`unpackFullBackup(archive, password, staging, usableBytes, syncDirectory)` turns a full backup into checked files beside the live data, or refuses it with one reason.
New: `Unpacked`, `RestoreRefusal`, `MAX_RESTORE_FILES` and `RestorePackageTest`.

## Why
ADR-0002 and ADR-0006 require a restore that first checks the whole archive and touches the live data only after that.
`BackupReader` checks the archive while it streams, so a file can be on the disk before a later check fails. `StagingFolder.fill` deletes it then.

## What the reader checks already
`BackupReader` checks the password, each block, each path, each size and each hash. It refuses a name twice, a name outside the manifest and a missing file. But "audio/A" and "audio/a" are two names for it.
It stops a file that is longer than its manifest says, so a small archive cannot fill the disk. It gives no link to its caller. This card repeats none of it.
The format limits the manifest to 64 MiB and pins that limit in `BackupManifestTest` and `BackupWriterTest`.

## A wrong password and a changed header look the same
The header holds the salt, the number of rounds and a check value of the password. A change of one of them gives the same answer as a wrong password, and no reader can tell them apart.
So the reason is `PASSWORD_NOT_ACCEPTED`, and a text to the user must name both: check the password, and if it is right, the file is damaged and another backup is needed.
A changed magic, version or KDF number, or a number of rounds outside its limits, gives NOT_SUPPORTED. A change of the nonce or of a later byte gives DAMAGED.
A run changed one bit in each byte of the header and in the first 24 bytes after it. It gave these reasons, and no file stayed.

## Two names, one file
On a file system that ignores case, a second file would replace the first one, and the restore would report Ready with a file lost. So each file is opened with `CREATE_NEW`, which fails if the file exists.
`BackupWriter` accepts such a pair, so an archive can hold one. The restore then refuses it on such a file system, although the archive is valid.
No backup of the app holds such a pair today: the ids of a property, an inspection and an imported photo come from `Uuid7Generator`, which writes lower case only. The camera gets its photo id from a caller that does not exist yet.
The card that connects the camera to `CameraPhotoIngestPipeline` (wave 2b of `plans/capture-2.md`, not registered) must take that id from `Uuid7Generator` too. That is what prevents the pair.
The private storage of an Android app is expected to keep "A" and "a" apart. No run on Android has shown it.

## The two limits
- Files: ADR-0006 asks for an explicit limit. A restore that refuses a valid backup loses the data of the user. A higher limit costs only a little more work on a hostile file. So the limit is what the format itself can hold.
  The shortest entry of a manifest is `audio/` with one character, an empty file and its comma: 114 bytes. So 64 MiB hold fewer than 588,674 files.
  `BackupWriter` has the same limit of 64 MiB and checks it before its first byte. So no backup can hold more files than this limit.
  With format v1 the size of the manifest therefore always stops a file first, and `TOO_MANY_FILES` cannot occur. It is a second barrier: if a later change raises the size of the manifest, the test of A8 fails and this limit is set anew.
- Space: ADR-0006 sets the spare space. The added 4096 bytes stand for the last block of a file, its folder and its metadata, so the sum is an estimate.
- The free space is read again before each file, because another app can use it. The composition card reads it once more before it asks for the replacement.

## Design notes
- A scope that is not full, a count and a sum are refused when the manifest arrives, before the first file.
- The caller holds the `StagingFolder` until the user has decided. So no second restore can change the files between the check and the confirmation.
- The caller never gives a folder with a confirmed replacement or old data: `fill` deletes the folder.
- The names `myinspection.db` and `media` are those of the live data. The replacement then only renames.
- The bytes are forced to the disk, because the old data is deleted after the replacement. The files are opened again for that, as in `StreamFileStager`.
- An unpacked file is plain data of the user. The folder must be private internal storage. The composition card of the plan chooses it, and T5-RESTORE-SWAP retries the cleanup at each start.
- The live data keeps its place until the replacement. So the phone needs room for both.
- The tests give the `StagingFolder` a deletion that notes each file. So they see which files an archive wrote before its refusal.

## Not proven
- The tests run on the desktop JVM. They show the calls that sync a folder, not a power cut.
- A manifest near 64 MiB is parsed whole in memory by the frozen reader. On a phone that can end in an OutOfMemoryError. `fill` then empties the folder and the error goes on.
- The branch of A10 for a file system that keeps case apart did not run. The drafter had only Windows, and the CI of the app runs on Windows too.
- The limit of 588,674 is tested with a small number through the parameter `maxFiles`, not with an archive of that size.

## Drafting evidence
Runs of 2026-12-24 on the prototype. RED and the mutants ran without Gradle, with the Kotlin 2.4.10 compiler and TestNG on the compiled classes of :core of 059d8eae.
- Gradle on a9b84ab3 with the prototypes of T5-STAGING-FOLDER and T5-RESTORE-UNPACK: one run of the `dod_command` options with both test classes ended with exit code 0. It ran 2 of 2 tests of this card on Windows. No test was skipped.
- RED, the stub of A11: 2 of 2 tests failed on their assertions.
- GREEN, the prototype: 2 of 2 passed.
- Mutants: 20 of 20 failed their named test.

## Size estimate
A prototype on 059d8eae, after T5-STAGING-FOLDER, changes 119 lines by `git diff --numstat`, all added: `RestorePackage.kt` 56, `RestorePackageTest.kt` 63.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the class passes.

## Attempt evidence
Runs of 2026-12-23 (UTC) on Windows 11 with JDK 17. No test was skipped. The mutants of the last column are in the list below the table.
"Unpack test" is `a full backup is unpacked and each folder is synced while no other run gets the folder`. "Refusal test" is `each refusal has its own reason and leaves no file`.

| Item | Proof | Result |
|---|---|---|
| A1 | Unpack test | Passed. F2, Y1, Y2 and D1 fail it |
| A2 | Unpack test, archive without a photo | Passed. M1 fails it |
| A3 | Refusal test | Passed. R1 to R4, K2, Y2 and U1 to U3 fail it |
| A4 | Refusal test, names of the deleted files | Passed. S1, S2, F1, P1 and P4 fail it |
| A5 | Refusal test, 8199 and 8200 bytes, no space, a tenth | Passed. P2, P5, P6, P7 and P8 fail it |
| A6 | Refusal test, free space falls after the database file | Passed. P3 and P9 fail it |
| A7 | Refusal test, `stuck` | Passed. K1 fails it |
| A8 | Refusal test, `what the format can hold` | Passed. F3 and F4 fail it |
| A9 | Diff: `walkBottomUp` gives a file before its folder, and `onFail` throws the failure of a listing | For the reviewer. No test sees the sync of a file or a folder that cannot be listed |
| A10 | Refusal test, `audio/A` and `audio/a` | Passed on a file system that ignores case. N1 fails it. The branch for the other file system did not run |
| A11 | The `dod_command` on 019359a9, the stub with the tests | Exit code 1. 2 of 2 tests failed on their assertions |

RED assertions: the unpack test `Expected value to be of type Unpacked$Ready`, actual `Unpacked$Refused`. The refusal test expected `PASSWORD_NOT_ACCEPTED, filesStay=false`, but found `WRITE_FAILED, filesStay=true`.
After the RED commit one parameter of a test helper got the name `passphrase`, because `scripts/check-secrets.ps1` took the old name with its type for a secret. No assertion changed.

Differences from the draft of the tests:
- The archives come from `BackupWriter.writeWith` with the few key rounds of `BackupTestFixtures`. The two manifests with large sizes come from `buildArchive`.
- A5 also has a manifest whose sizes add up to more than a Long can hold.

Repair of R3 decision 1, F1: the reader wraps a failure of `usableBytes`, and the function reported it as WRITE_FAILED. Now a wrapped failure that is no IOException goes to the caller after the cleanup.
- RED on 42792c08: exit code 1. The refusal test failed with `call 1. Expected an exception to be thrown, but was completed successfully with the result: Refused(WRITE_FAILED)`.
- The refusal test throws at the manifest, at each of the two files and at the first sync, and expects the same exception and no folder.
- An archive can hold a name such as `audio/a?`, which Windows refuses with an InvalidPathException. R2 asks for a refusal there, so it stays WRITE_FAILED, and the test shows it on Windows.

Mutants on 0a84f768: 29 of 29 failed the named test in one Gradle run, and the unchanged copy passed 2 of 2.
- Scope: S1 a property package is taken, S2 it is refused only after its files are written.
- Files: F1 no limit, F2 the limit is one too low, F3 the constant is one lower, F4 one higher.
- Space: P1 no check before the first file, P2 an exact fit is refused, P3 no check at a file, P4 the spare space is not kept, P5 it is only 512 MiB, P6 it is only a tenth, P7 the 4096 bytes are left out, P8 the sum overflows, P9 the check at a file ignores the spare space.
- Folders: M1 no media folder without a photo, Y1 an outer folder is synced first, Y2 no folder is synced.
- Reasons: R1 a wrong password reads as damage, R2 a lost source reads as damage, R3 an unknown format reads as damage, R4 damage reads as a failed write.
- Result: K1 files that stay are not reported, K2 a refusal keeps the files, N1 a second name replaces the file, D1 another file is given as the database.
- Failures of the sink: U1 each one is swallowed, U2 a name that the system refuses is thrown, U3 only an IOException is unwrapped.

Size by `git diff --numstat`: 120 added lines, `RestorePackage.kt` 56 and `RestorePackageTest.kt` 64.
