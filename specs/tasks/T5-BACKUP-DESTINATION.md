---
id: T5-BACKUP-DESTINATION
title: A new backup gets a file name with its date and time, and none starts in a document that is known to lie in a folder that Android deletes with the app
status: todo
depends_on: [T5-BACKUP-PASSWORD, T5-BACKUP-PAGE-FACTS]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupDestination.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupHealth.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupTexts.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupDestinationTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupHealthTest.kt
  - specs/tasks/T5-BACKUP-DESTINATION.md
plan_ref: plans/backup-page.md
sweep: "git grep -n 'myinspection-backup\\|Android/media' on 7a260afc5: T5-BACKUP-IO names the file form, and two plans name the two folders. No code of the app makes a file name for a backup or looks at its folder. Only BackupPasswordForm.take gives a password."
requirements:
  - R1. The file name of a new backup shall be myinspection-backup-YYYYMMDD-HHmm.mibk, in the time zone of the device.
  - R2. IF the storage provider of Android names a document in Android/media or Android/data of the app, below the root of a volume, THEN no backup shall start there, and the entries of the password shall stay.
  - R3. IF an address names neither of the two, THEN the app shall start the backup and claim nothing about the folder, because another provider can hide it.
  - R4. WHEN a start is asked for, the app shall take the password once and give it to that start. Entries that give no password shall stay as they are.
  - R5. IF the form has no password, or another backup is not finished, THEN the app shall say that no backup started and why.
  - R6. IF an attempt ended without a verified backup and no write is on record, THEN the page shall name the file and say that the user can delete it if it is empty.
forbid:
  - A delete of a document by the app, a picker, a screen or a call of a ContentResolver
  - A change to context/DESIGN.md, to a frozen path or to core, a new dependency or a new permission
non_goals:
  - "The picker, the name that the provider gives and the start on the page: T5-BACKUP-ACTION"
  - "The folder of an automatic backup: T5-BACKUP-IO"
acceptance:
  - "A1 [R1] BackupDestinationTest, the file name has the date and the time of the place of the user (dod)."
  - "A2 [R2][R3] BackupDestinationTest, only an address that is known to name an outer folder of the app is refused. Refused: both folders, another volume, other capital letters and the folder itself. Not refused: the same path below Download or below the volume home, a longer package name, another folder of Android, an id without a volume, an id that is encoded twice or not at all, and three unknown providers with the same id (dod)."
  - "A3 [R2][R4][R5] BackupDestinationTest, a start gives the password once, and each refusal has its reason and its text. After a refused folder and with two different entries the form keeps its entries. After a start and after a refused start it is empty (dod)."
  - "A4 [R6] BackupHealthTest, the latest attempt shows its phase while it runs, and then its end and what stays: each outcome without a write names the file, but a verified backup and a file with content do not (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and the final signatures: an empty file name, no refused folder, a start that does nothing, and no line for the file. Three tests of BackupDestinationTest and the one of A4 fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*"
dod_exit: 0
dod_assert: Every test of the package feature.backup passes. With the test commit of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the name ignores the zone, has a clock of 12 hours or a colon (A1); one of the two folders is allowed, a third one is refused, letters count, a longer package name is refused, the folder itself is allowed, the package name is a pattern, the folder can lie anywhere in the path, home is a volume, no volume is needed, each provider or one with a longer name is trusted, the id is not decoded or decoded twice, an open slash counts (A2); the folder check comes after the password, a refusal clears different entries, a refused start is silent (A3); the file is not named, a verified file, a file with content or an unfinished file gets the line (A4); a blank name is shown (A3)
doc_sync: None after merge.
---

# T5-BACKUP-DESTINATION

## Deliverable
`BackupDestination.kt`: the file name, the check of the folder and the start with its three refusals. No screen calls them yet. `BackupHealth` gets one line for a file that no backup wrote to.

## Texts
All are new. They were decided on 2026-12-29 in the orchestrating session, with the advice of Codex, under a delegation of the owner. IF the owner changes a word later, THEN a small card changes `BackupTexts.kt`.

| When | Text |
|---|---|
| The folder is one of the app | No backup started. Android deletes this folder when you remove the app or delete its data. Choose another folder |
| The two entries give no password | No backup started. Enter the same password in both fields |
| Another backup is not finished | No backup started, because another one was not finished. Enter the password again |
| No write is on record | The app has no record of writing to {name}. If that file is empty, you can delete it |

## Decisions
- **The file name is the one of T5-BACKUP-IO.** So a manual and an automatic backup look the same in a folder. It holds no address and no name of a person.
- **Only a password that was handed over leaves the form.** After a refused folder the entries stay, and the user only chooses again. Entries that are empty or differ stay as they are, because `BackupPasswordForm.take` changes nothing then. So the text for them asks for both fields, which is right for empty and for different entries. After a start, also a refused one, the form is empty.
- **The app refuses a folder only when it knows it.** It knows one form: an address of `com.android.externalstorage.documents` with the id `<volume>:Android/media/<package>` or `<volume>:Android/data/<package>`, and then the end or a slash.
- The source of that provider proves the form. Its `getDocIdForFile` gives the id of the root, a colon and the path below that root (`ExternalStorageProvider.java`, read for Android 8 to 12, 14 and main).
- Up to Android 10 that provider also has the root `home`, the folder Documents. A path below it is not one of the two folders, so it is not refused.
- Shared storage takes capital and small letters as the same, and so does this check.
- **Each other address is unknown.** The app starts the backup and claims nothing about the folder. The Downloads provider stays unknown too. Its root is the folder Download (`DownloadStorageProvider.java`, main), so a new document there lies outside the two folders.
- Android itself hides `Android/data` in the picker of newer versions. The check stays for older ones.
- **A start can be refused just after a backup ended.** The state shows the end a moment earlier than `OneRun` is free, and `OneRun` then closes the password. The text asks for it again.
- **The last text says what the app has on record.** The picker makes an empty document before a backup starts. The app deletes none (`plans/backup-page.md`, point 6).
- A file with content has its own text already, so it gets no second one.

## Not proven
- No document of a real provider was looked at. The addresses of the tests follow the source of Android. T5-BACKUP-ACTION and the device evidence of the plan do that.

## Order
It can start now: T5-BACKUP-PAGE-FACTS is merged. It shares `BackupTexts.kt` with T5-BACKUP-PAGE and T5-BACKUP-ENTRY-FORM, so it runs beside neither. It shares no file with T5-BACKUP-COMPOSITION, T5-BACKUP-FIRST-FILE, the camera cards or the report cards.

## Drafting evidence
Runs of 2026-12-29 on 7a260afc5, with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle where not said.
- RED, the stub of A5: 4 tests failed on an assertion, the three of `BackupDestinationTest` and the one of A4.
- GREEN, the prototype: the 19 tests of six classes of the package passed, with this prototype alone on that master.
- Mutants: 26 of 26 failed the test that the front matter names, and the unchanged control passed.
- Gradle did not run on this card alone. The first run of the `dod_command` is the one of the lane.
- The local value in `startBackup` is called `taken`. `scripts/check-secrets.ps1` takes a value that is named after a password for a secret (L353).

## Size estimate
A prototype changes 89 lines by `git diff --numstat`, added/deleted: `BackupDestination.kt` 34/0, `BackupHealth.kt` 4/1, `BackupTexts.kt` 9/0, `BackupDestinationTest.kt` 38/0, `BackupHealthTest.kt` 3/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `BackupDestinationTest`: `the file name has the date and the time of the place of the user`, in the `dod_command` on 46abec129 | Exit 0, 31 tests, 0 failed, 0 skipped. Mutants M01 to M03 fail the test. |
| A2 | `BackupDestinationTest`: `only an address that is known to name an outer folder of the app is refused`, in the same run | Pass. Mutants M04 to M20 fail the test. |
| A3 | `BackupDestinationTest`: `a start gives the password once, and each refusal has its reason and its text`, in the same run | Pass. Mutants M21 to M24 and M29 fail the test. |
| A4 | `BackupHealthTest`: `the latest attempt shows its phase while it runs, and then its end and what stays`, in the same run | Pass. Mutants M25 to M28 fail the test. |
| A5 | The `dod_command` on the test commit d46c81035, with the final signatures and functions that do nothing | Exit 1, 31 tests, 4 failed: the three tests of `BackupDestinationTest` and the one of A4, each with a `java.lang.AssertionError`. |

The first test commit, 1b31e179d, also gave exit 1 with the same four failures. The second one only moved the assertion for a file without a name to the test of A3, where the front matter asks for it.

Mutants on 46abec129, all in one Gradle run, each in a copy of its own. The unchanged copy passed, and each of the 29 mutants failed its named test:
- A1: M01 the name ignores the zone. M02 a clock of 12 hours. M03 a colon in the name.
- A2, the folder: M04 data is allowed. M05 media is allowed. M06 a third folder is refused. M07 letters count. M08 a longer package name is refused. M09 the folder itself is allowed. M10 the package name is a pattern. M11 the folder can lie anywhere in the path.
- A2, the volume: M12 home is a volume. M13 an empty volume is enough. M14 an id without a colon is enough.
- A2, the address: M15 each provider is trusted. M16 one with a longer name is trusted. M17 the id is not decoded. M18 it is decoded twice. M19 an open slash counts. M20 a broken escape ends the app.
- A3: M21 the folder check comes after the password. M22 a refusal clears different entries. M23 a refused start is silent. M24 a refused folder is ignored. M29 a blank name is shown.
- A4: M25 the file is not named. M26 a verified file, M27 a file with content and M28 an unfinished file get the line.

Each guard of the change has its loosened form in this list.
The prototype ended with an exception on an address with a broken escape. The change treats that address as unknown, as R3 asks, and M20 holds it.
Size by `git diff --numstat`, the card file not counted: 101 lines added, 1 deleted.
