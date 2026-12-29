---
id: T5-RECORDS-CLOSED-WARNING-2
title: The screen "Records are closed" warns the user against clearing the data of the app (replaces T5-RECORDS-CLOSED-WARNING)
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/AppRoot.kt
  - android/app/src/test/kotlin/nz/myinspection/app/AppRootTest.kt
  - specs/tasks/T5-RECORDS-CLOSED-WARNING-2.md
plan_ref: plans/backup-restore.md
sweep: "On 011625095, git grep -n 'Records are closed\\|clear the app' -- android context finds AppRoot.kt only. AppRoot has two closed screens: one for an open recovery step, one for an SQLite error."
requirements:
  - R1. WHILE a recovery step has not finished, the screen "Records are closed" shall tell the user not to clear the data of the app and not to uninstall it, because that deletes the records on this device.
  - R2. The screen "Records are closed" shall not say that no record was deleted, because the app does not know that there.
  - R3. The text of the screen "Couldn’t open your records" shall stay as it is.
forbid:
  - A change to the heading, the button or the layout of the two screens
  - A change to context/DESIGN.md, to a frozen path or to core, a new dependency or a new permission
non_goals:
  - "The texts of a restore that the app refused: T5-RESTORE-TEXTS"
  - "What the user reads after a restore has ended: T5-RESTORE-END"
acceptance:
  - "A1 [R1][R2][R3] AppRootTest, each closed screen warns against clearing the data of the app. The test compares both texts whole (dod)."
  - "A2 The other 4 tests of AppRootTest stay as they are and pass (dod)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test and the two texts as constants, and the text of Records are closed is the old one. The new test fails on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.AppRootTest"
dod_exit: 0
dod_assert: Every test of AppRootTest passes. With the test commit of A3 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the test of A1 - the warning stands only after an SQLite error, Records are closed says that nothing was deleted, the SQLite text loses its first sentence
doc_sync: None after merge. The PR body says that it closes issue 920.
---

# T5-RECORDS-CLOSED-WARNING-2

## Deliverable
`AppRoot.kt`: the text of the screen "Records are closed" ends with the warning that the other closed screen has. This closes issue 920. A user sees it after the merge.

## Why
Since T5-RESTORE-SWAP this screen also shows when an open restore cannot end at the start of the app. For a lasting fault, `Try again` gives the same screen each time. A user who then clears the data of the app deletes all records on the device.

## Text
| Screen | Text |
|---|---|
| Records are closed | A recovery step has not finished. Your inspection records stay closed until it does. Don’t clear the app’s data or uninstall the app: that deletes the records on this device. |
| Couldn’t open your records | This error did not delete any records. Don’t clear the app’s data or uninstall the app: that deletes the records on this device. (as before) |

The text was decided on 2026-12-29 in the orchestrating session, under a delegation of the owner. IF the owner changes a word later, THEN a small card changes `AppRoot.kt`.

## Decisions
- **The two texts share one constant for the warning.** So a later change reaches both screens.
- **The sentence about deleted records stays only on the other screen.** A recovery step can have stopped at any point, and this screen does not know at which one.
- **R3 stays.** The first sentence of "Couldn’t open your records" says only that the SQLite error deleted nothing: `onCorruption` of `AppDatabaseDriver.kt` keeps a damaged file, and a failed migration rolls back. It does not say that the records are undamaged, or what an earlier confirmed restore replaced. Codex asked to drop the sentence at the start check of 2026-12-29. A second, independent reader checked each way in which Android can delete the file and decided that it stays.

## Not proven
- The test compares the texts. It does not draw the screen. The layout stays as it is and scrolls.

## Replaces
T5-RECORDS-CLOSED-WARNING stopped at its ship on 2026-12-29, 11:16 UTC, because the account had used its hourly limit of GitHub requests. Nothing was pushed. Its candidate 61dd47a8f passed the DoD, and R3 passed at decision 1 without a finding. The code commits of that branch are 34de210d7 (the test commit) and 06fdaf362. This card carries the same change and asks for no other.

## Order
It can start now. It shares `AppRoot.kt` with T5-ERASURE-RESUME, which is not started. It shares no file with a running lane.

## Drafting evidence
Runs of 2026-12-29 on the code of 011625095, with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle where not said.
- RED, the stub of A3: the new test fails on an assertion.
- GREEN, the prototype: 5 tests pass, the new one and the 4 that were there.
- Mutants: 3 of 3 fail the test of A1.
- One Gradle run on a tree with the files of this card and of T5-RESTORE-TEXTS, with the filters of both cards: exit code 0, and the 5 tests of `AppRootTest` passed. The two files of this card are the same since.

## Size estimate
A prototype changes 20 lines by `git diff --numstat`, added/deleted: `AppRoot.kt` 7/5, `AppRootTest.kt` 8/0.

The budget of 120 is the stop limit of the owner. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the class passes.

## Attempt evidence
The RED commit is `6ed893864`. The code is in `ebfbc3558`. The later commit changes only this card file.
Both commits carry the change of `34de210d7` and `06fdaf362` from the branch T5-RECORDS-CLOSED-WARNING, line for line.
The size is 20 changed lines by `git diff --numstat` against the base `66d62dc33`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `AppRootTest`, each closed screen warns against clearing the data of the app | passed |
| A2 | The other 4 tests of `AppRootTest`, unchanged | passed |
| A3 | The RED run below | exit 1 |

GREEN: the `dod_command` on `ebfbc3558`, 2026-12-29T11:34Z: exit 0, 5 tests, 0 failures.

### RED (A3)
The `dod_command` ran on `6ed893864`, ended 2026-12-29T11:30Z: exit 1, 5 tests, 1 failure. That commit holds the test and the two texts as constants, the first one with the old words.
The new test failed on its first assertion: `expected [A recovery step has not finished. Your inspection records stay closed until it does. Don’t clear the app’s data or uninstall the app: that deletes the records on this device.] but found [A recovery step has not finished. Your inspection records stay closed until it does.]`.

### Mutants
They ran on `ebfbc3558` in one Gradle run, each on its own copy of `AppRoot.kt`, with the control green. The test of A1 failed for each.

| Mutant | Result |
|---|---|
| The warning stands only after an SQLite error | killed |
| Records are closed says that nothing was deleted | killed |
| The SQLite text loses its first sentence | killed |

The change adds no guard. No test covers which of the two constants each screen takes; that is by reading.

### Device check
`verify-main-screen` covers `AppRoot.kt`. Part 1 ran on `emulator-5580`, API 35, with the APK of `ebfbc3558`, sha256 `6efa80dc1d7da9897886bdd442f33c533ff4c0935153a663cde9a54f4dbc1da0`: driver exit 0, last line `job: 0 left`.
It shows that the root still opens the app. It opens no closed screen, so the longer text was not seen on a device.
This is the second run. The first one ended with driver exit 1 after the row root: its picture was fully black, the status bar included, and the tap on Schedule had no effect. So the display was off, and the driver does not wake it.

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `582a719cae865f5dd64774687abcffe7f2150b572858507344a5720c26919a61` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `512e2823bc4f73d04b21e173824e8b2010e7f16a59a7abd6e0028e3f6bf38204` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `b6af881abd6897be0e4cfc2b97d0e81488efbd0c63aeaef1772de337846c0ae3` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `ea3d18296936d02bf6b07f934e6c002b3eddd8728aa29134aca590c3400eb0db` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `3c34d3847660639736fcd478363fc2a469b2c9c730314a90728e56811944176c` | Met |
| quality-Medium | above:Photo quality|New photo quality, seen:Medium, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Medium=True, no:Schedule=True, no:Settings=True | quality-Medium.png sha256 `63924a3c6c428884de52f233fce820ddf1764f8bd03dc76feb0addc95aab1ea5` | Met |
| left-Medium | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Medium.png sha256 `3c34d3847660639736fcd478363fc2a469b2c9c730314a90728e56811944176c` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `2e3ebeb11e48948c2e10b4b4a979b20fc510131444c4a91490ae8e1cba4568d7` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `4dc75369221fc3e60618bfa6b6dcd9543e4215573d247f5ec09647a65b5c84f3` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `2e3ebeb11e48948c2e10b4b4a979b20fc510131444c4a91490ae8e1cba4568d7` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `2e3ebeb11e48948c2e10b4b4a979b20fc510131444c4a91490ae8e1cba4568d7` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `37fc7e68a51b0db89ac735ff11e4a4e1aebd2a18612b32f16655360a9849fd03` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `88c95044be0ecbccd31f385a2862cc7cc121fe1d12b8cfaadd73b58e570efd17` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `75f007e09f90e9deab6724d4bdbf86f95551538a7f02781c6cf3c25f4c2af5ef` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `7ed6d13a197952d40f4983dd6dbbba8781e8f9d9534b6a84dfdf71fbefe5465f` | Met |
| video | finished file that lasts to the step-3 tap (150.5 s) | 159.2 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `5dc73fb83cd13611ad4452382f02102d6cdedabb4f6c8216fe890a2ff119b1a7` | Met |
