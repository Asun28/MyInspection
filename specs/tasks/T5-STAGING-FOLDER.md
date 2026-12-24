---
id: T5-STAGING-FOLDER
title: StagingFolder gives one run a private folder, deletes it after a failure without following a link, and reports a file that stays
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/StagingFolder.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/StagingFolderTest.kt
  - specs/tasks/T5-STAGING-FOLDER.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. WHILE one StagingFolder holds a folder, StagingFolder.claim shall return null for the same folder, also under another name of it or through a link in its parent folders.
  - R2. WHEN fill starts, StagingFolder shall delete all that is in the folder before the work runs.
  - R3. IF something of an earlier run cannot be deleted, THEN fill shall throw an IOException without running the work.
  - R4. IF the work throws anything, THEN fill shall delete the folder with all in it and throw the same failure.
  - R5. IF an entry cannot be deleted, THEN StagingFolder shall delete the other entries and report that something stays: clear returns false, and the failure of fill carries one suppressed IOException.
  - R6. WHEN it meets a link or a junction, StagingFolder shall delete the link itself and nothing that the link points to.
  - R7. WHEN close is called, StagingFolder shall give up only its own claim and refuse later work.
  - R8. WHILE the work of fill runs, StagingFolder shall refuse a call of fill, clear or close from the work and let such a call from another thread wait.
forbid:
  - A change to a file outside allow_paths
  - A use of StagingFolder in the app before T5-RESTORE-UNPACK
non_goals:
  - "The choice of the folder: the composition card of plans/backup-restore.md"
  - "A second process. The app declares no android:process, so its workers run in the app process."
  - "A protection against a program that changes the folder during a run. The folder is private to the app."
acceptance:
  - "A1 [R2][R4] StagingFolderTest - the work sees an empty folder, and its files stay after it returns. After an IOException, an IllegalStateException and an OutOfMemoryError the folder is gone and the same failure is thrown (dod)."
  - "A2 [R6] StagingFolderTest - a link in the folder, and a folder that is a link itself, are deleted. The file that they point to stays (dod)."
  - "A3 [R3][R5] StagingFolderTest - with one file of three that cannot be deleted, the other two are deleted. The failure carries one IOException, clear returns false, and the next work does not run (dod)."
  - "A4 [R1][R7][R8] StagingFolderTest - a second claim gets null before and during the work, also through a parent step and a dot at the end. The work cannot fill, clear or close its folder, and a close from another thread waits. A claim after close succeeds, a second close of the first run keeps the claim of the second run, and the first run can delete nothing more (dod)."
  - "A5 [R1] StagingFolderTest - with a claim on real/staging, a claim on alias/staging gets null, where alias is a link to real. The same holds for a folder whose parent does not exist yet (dod)."
  - "A6 The two tests with a link skip with the reason 'this system refuses a link to a folder' if the system does so. Attempt evidence names each skipped test, and a skipped test is no evidence for A2 or A5 (reviewer-verified)."
  - "A7 RED first - the test commit holds a StagingFolder that gives each claim, deletes nothing and only runs the work. The DoD exits 1, and all five tests of StagingFolderTest fail on their assertions. Attempt evidence holds the exit code and the failed tests."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.StagingFolderTest"
dod_exit: 0
dod_assert: StagingFolderTest passes - one run holds the folder, a failure leaves nothing or is reported, and a link never leads to a deletion outside the folder. With the stub of A7 it exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a link is followed (A2); earlier files stay, or work runs beside them (A1, A3); no cleanup after a failure, or only after an IOException, or not after an Error (A1); a cleanup failure is not reported, or hides the first failure (A3); the first undeleted file stops the cleanup (A3); a deletion failure counts as done (A3); two runs hold the folder (A4); another name of the folder, or a dot at its end, is another claim (A4); a link in the parents gives another claim, also before the folder exists (A5); the claim stays after close (A4); a second close frees the claim of another run (A4); a closed folder still deletes (A4); the work clears, fills or closes its folder (A4); a close does not wait for the work (A4); a failure leaves the folder in work (A1)
doc_sync: None after merge.
---

# T5-STAGING-FOLDER

## Deliverable
`StagingFolder.claim(folder)` gives one run a folder for unfinished files, or null while another run has it.
`fill { … }` runs the work in the empty folder. `clear()` deletes the folder. `close()` gives up the claim and deletes nothing.

## Why
A restore unpacks private data into a folder beside the live data, and a backup copies the database into one. Both must leave nothing after a failure.
`File.deleteRecursively` of the Kotlin library is not safe for that. It follows a link, and a caller can ignore its result.

## Proof of the link
A run on Windows 11 put a junction into a staging folder that pointed to a folder with a photo outside it.
`File.deleteRecursively` and `Path.deleteRecursively` of Kotlin 2.4.10 each deleted the photo.
A symbolic link could not be made on that system. For a symbolic link the byte code is the evidence: the walk of `File.deleteRecursively` asks `File.isDirectory`, which follows a link, and then lists the folder.
Nothing in the app creates such a link today, and an archive cannot contain one. This card removes the case, because the loss would be the live photos.

## Design notes
- `NoFollowLeafDeletion` deletes one regular file and refuses a folder and a link. So it cannot empty a folder, and it stays as it is.
- Without `FOLLOW_LINKS`, Java reports a junction as a directory that is also "other". So the check needs both `isDirectory` and `isOther`.
- `fill` catches `Throwable` and throws it again. So each unsuccessful end is cleaned, an error of the Java machine included.
- The caller learns of a file that stays from the suppressed exception, or from a second `clear()`, which returns false.
- `fill` keeps the files after a success, and the claim stays until `close`. So no second run can change files that a user is about to confirm.
- The claim follows the pattern of `ImportCommitter` and is kept in memory. After a killed process the claim is gone, and the files stay until the next `fill` or `clear`.
- `close` removes the claim only if this StagingFolder still holds it, in one step of the map. So a late second close cannot free the claim of the next run.
- "." and ".." are taken out of the path first. A name such as `staging/.` would hide that `staging` is a link.
- The parent folders are resolved for the claim, because the data folder of an Android app has two names. The folder itself is not resolved: if it is a link, the link is what gets deleted.
- `File.canonicalFile` is not enough. On Windows with JDK 17 it keeps a junction, as ADR-0006 records for T1-STORAGE-PATH-BOUNDARY. Then `real/staging` and `alias/staging` got two claims, and each run could delete the files of the other one.
- `Path.toRealPath` needs an existing path. So the claim resolves the part that exists and adds the rest. A parent that is a link to nothing gives an IOException.
- `resolveStorageDirectory` does the same for the storage policy, but it is internal in :app, and :core cannot use it.
- `claim(folder, deleteEntry)` is internal. The tests use it to make one deletion fail on each system.

## Not proven
The tests run on the desktop JVM: with a junction on Windows and a symbolic link elsewhere. Nothing ran on Android.

## Drafting evidence
Runs of 2026-12-24 on the prototype. RED and the mutants ran without Gradle, with the Kotlin 2.4.10 compiler and TestNG on the compiled classes of :core of 059d8eae.
- Gradle on a9b84ab3 with the prototypes of T5-STAGING-FOLDER and T5-RESTORE-UNPACK: one run of the `dod_command` options with both test classes ended with exit code 0. It ran 5 of 5 tests of this card on Windows, with junctions. No test was skipped.
- RED, the stub of A7: 5 of 5 tests failed on their assertions.
- GREEN, the prototype: 5 of 5 passed, the two tests with a junction included.
- Mutants: 22 of 22 failed their named test.
- TestNG skips a test method that returns a value, without a word. A test that ends with `assertFailsWith` needs the return type `Unit`.

## Size estimate
A prototype on 059d8eae changes 119 lines by `git diff --numstat`, all added: `StagingFolder.kt` 54, `StagingFolderTest.kt` 65.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the class passes.
