---
id: T5-LOCAL-DATA-ERASURE
title: The page Delete all local data shows what goes and what stays, and deletes everything of the app after the word ERASE
status: todo
depends_on: [T5-ERASURE-PLACES, T5-ERASURE-RULES, T5-ERASURE-RUN, T5-ERASURE-RESUME, T5-ERASURE-DOCS, T5-BACKUP-RUN-RECORD]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/settings/erasure/LocalDataErasureScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/settings/erasure/ErasureRules.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/settings/erasure/LocalDataErasureScreenTest.kt
  - specs/tasks/T5-LOCAL-DATA-ERASURE.md
plan_ref: plans/local-data-erasure.md
sweep: "On 117f122a, SETTINGS_ROOT of AppHost.kt holds one row, and FieldLedgerNavigationBarTest compares the pages with a bottom bar. The drafter repeats the sweep after the Backup page is merged."
requirements:
  - R1. Settings shall end with the heading Danger zone and the row Delete all local data, which opens the page without the bottom bar.
  - R2. The page shall show the texts of ErasureTexts about what is deleted, what is not deleted, and that the app closes. It shall show backupLines with the last verified backup, or with null without one.
  - R3. WHEN the user taps Back up current data, the app shall open the Backup page.
  - R4. WHEN the user taps the delete button, the page shall call EraseAllData.start once, off the main thread. The button shall work only when erasureUi allows it.
  - R5. WHILE the deletion runs, Back and every other way out of the page shall do nothing.
  - R6. IF start returns false, THEN the page shall say that nothing was deleted, and work again.
forbid:
  - A release, or a build for the phone of the owner, that shows this page before a restore works in the app
  - A deletion or a change of a document outside of the app
  - A text that says or suggests that a backup brings back settings or report PDFs
  - A text of the page outside of ErasureRules.kt, except the labels of its buttons and headings
  - Any use of a physical phone, adb kill-server, or an adb device call without -s
non_goals:
  - "The clearing of contacts after a tenancy (T5-RETENTION) and the archive of photos (T5-LOCAL-MEDIA-RETENTION)"
  - "An account, a deletion in a cloud, or an erasure from another device"
  - "The focus on the row after Cancel, which context/DESIGN.md asks for. No row of Settings has it yet. A follow-up issue holds it"
  - "The clipboard. The page says that a copied notice can stay"
acceptance:
  - "A1 [R4][R6] LocalDataErasureScreenTest, only a deletion that did not start gives the page back (dod)."
  - "A2 [R1][R5] LocalDataErasureScreenTest, the page covers the bottom bar, so no other page opens during the deletion (dod)."
  - "A3 [R2][R4][R5] The composable takes each text and each state from ErasureRules.kt, a second tap in the step ERASING starts nothing, and AppHost passes a start that runs on Dispatchers.IO (reviewer-verified against the diff)."
  - "A4 [R1][R2][R3][R4][R5] Attempt evidence holds the rows of section Device check on the emulator with the candidate APK, each Met with its command output or its capture (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, the page in AppPage with a bottom bar, and a stepAfter that always returns REVIEW. Both tests fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.settings.*" --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: LocalDataErasureScreenTest passes, and the other tests of the settings and of the navigation pass. The run starts no device. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a deletion that started gives the page back (A1); a deletion that did not start blocks the page (A1); the page shows the bottom bar (A2)
doc_sync: None after merge. T5-ERASURE-DOCS changed the documents.
---

# T5-LOCAL-DATA-ERASURE

## Before the start
This card does not start as it stands. It waits for:
1. A restore that works in the app. No release, and no build for the phone of the owner, shows this page before that.
2. The cards Composition, Page and Action of `plans/backup-page.md`, which are not drafted yet. They bring the last verified backup, the page behind `Back up current data`, and the state of a running backup.

A drafter then names those cards in `depends_on`, and replaces the three values that the prototype holds fixed.
The drafter also compares each row Deleted of T5-ERASURE-RULES with what the app holds at that time.

## Deliverable
The last card of the erasure. It gives the user the row, the page and the only call of `EraseAllData.start`.

## The old form of this card
Until 2026-12-24 this card asked for the whole erasure in one piece: a deletion of each category by the app, a check of each one, and the diagnostics database last. The limit of 120 changed lines and the rulings of the owner replaced it. `plans/local-data-erasure.md` lists each difference. The id stays, because T5-PROPERTY-RESTORE-INTEGRATION and T7-SMOKE-POLISH wait for the page.

## Texts
All other texts come from T5-ERASURE-RULES.

| Use | Text | Source |
|---|---|---|
| Row and title | Delete all local data | `context/DESIGN.md` |
| Heading on Settings | Danger zone | `context/DESIGN.md` |
| Second action | Back up current data | `context/DESIGN.md` |
| Headings | Deleted from this device, Not deleted, Last verified backup | ruling, 2026-12-25 |
| Before the word | When you tap Delete all local data, MyInspection closes and Android deletes the data. When you open MyInspection again, it is empty. | ruling, 2026-12-25 |
| Buttons | Delete all local data, Cancel | `context/DESIGN.md` |

## Device check
On an emulator with API 35, with the debug APK of the candidate, never on a phone, and `-s` in each adb call. The data is made up. Captures go outside every checkout.

| Row | Steps | Met when |
|---|---|---|
| page | Open the page at 100% and at 200% text, once before the first verified backup and once after it | A capture shows each text, and the lines about the backup differ. The delete button is off for an empty field and for `erase` |
| leave | Tap Cancel, and use Back | Settings shows again, and all data is there |
| backup | Tap Back up current data. Then open this page during a backup, and type `ERASE` | The Backup page opened. During the backup the delete button is off, and the page says why |
| delete | Before it: a property with an inspection and a photo, a changed photo quality, a reminder, and a verified backup in Documents. Type `ERASE` and tap | The app closes. `run-as` lists no database, photo, preferences file or marker. `dumpsys` lists no job, alarm or notification of the package |
| again | Open the app | It shows no property, and the photo quality has its first value |
| outside | Compare the SHA-256 of the backup document before and after | It is the same |

## Not proven
- The way after a refusal has no device check, because Android refuses this call only for a protected package.
- The step of the page is not saved on purpose. A saved step would show a deletion that no longer runs. So a new activity during the deletion, for example after a rotation, shows the page from its first step until Android ends the app.
- No test taps the button twice in one frame. The page checks the step in the tap itself (A3).
- The row delete runs on an emulator, not on the phone of the owner.

## Order
Last. T5-PROPERTY-RESTORE-INTEGRATION and T7-SMOKE-POLISH wait for it.

## Drafting evidence
Runs of 2026-12-25 with the Kotlin 2.4.10 compiler, its Compose plugin and TestNG, without Gradle. The prototype compiles with fixed values for the last backup, the running backup and the Backup page. No device showed the page.
- RED, the stub of A5: 2 of 2 tests of the page failed on an assertion. The bottom bar of the stub also failed one test of the navigation.
- GREEN, the prototype: 2 of 2 passed, and the tests of the navigation passed.
- Mutants: 3 of 3 failed a named test, and the unchanged control passed.
- Gradle: not run on this form. A run of 2026-12-24 passed 126 JVM tests on the earlier form of the cards, before the rulings of 2026-12-25.
- After these runs, `AppHost.kt` was merged by hand with the page New inspection of T2-CAP2-UI-SETUP. No compiler saw the merged file.

## Size estimate
A prototype changes 98 lines by `git diff --numstat`, added/deleted: `LocalDataErasureScreen.kt` 62/0, `LocalDataErasureScreenTest.kt` 15/0, `AppHost.kt` 15/4, `AppNavigation.kt` 1/0, `ErasureRules.kt` 1/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.
