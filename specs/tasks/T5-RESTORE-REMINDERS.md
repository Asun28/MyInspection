---
id: T5-RESTORE-REMINDERS
title: A planned reminder shows only if the data of the app still holds its inspection with the same due date
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ReminderWorker.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/schedule/ReminderWorkerTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/schedule/ReminderSchedulerTest.kt
  - specs/tasks/T5-RESTORE-REMINDERS.md
plan_ref: plans/backup-restore.md
sweep: "On 5ab40d30, git grep under android for ReminderDeliveryRunner( : ReminderWorker.kt, ReminderWorkerTest.kt and ReminderSchedulerTest.kt. git grep for OCCURRENCE_SUPERSEDED: the receipt store accepts this cause, and no product code writes it. No product code calls reminderScheduler(, so no user can plan a reminder yet."
requirements:
  - R1. WHEN a planned reminder runs and Android lets the app show notifications, the worker shall read the schedule of the app, as the Schedule page does, before it prepares a notification.
  - R2. IF that schedule holds no occurrence with the property, the type and the due date of the reminder, THEN the worker shall show nothing and close the receipt as TERMINAL with the cause OCCURRENCE_SUPERSEDED.
  - R3. IF that schedule cannot be read, or the app is in Maintenance, THEN the worker shall show nothing, keep the receipt RETRYABLE with a failure of the kind IO, and ask for a retry, at every attempt of the work. IF the receipt cannot be written, THEN the work ends with FAILURE, as before.
  - R4. A reminder that is still due shall be delivered as before.
forbid:
  - A change to ReminderScheduler.kt, ReminderReceiptStore.kt, the text of the notification, a frozen path or a dependency
  - A deletion of planned work or of a receipt. A deleted receipt would let a reminder show twice
  - A second way to open the database. The worker uses AppComposition.forProcess, as the photo cleanup does
non_goals:
  - "The control that plans a reminder: the later cards of plans/schedule-notice-ui-verification.md"
  - "New reminders for the inspections that a restore brings. The user asks for them"
  - "A reminder that shows already when the restore starts"
acceptance:
  - "A1 [R1][R2] ReminderWorkerTest, a reminder whose inspection is gone or has another due date closes without a notification - no property, another property, another type, a later date and no past inspection, each from three phases. No notification is prepared, and nothing is logged. A close that cannot be written gives FAILURE and one log record (dod)."
  - "A2 [R3] ReminderWorkerTest, a schedule that cannot be read is retried at every attempt without a notification - attempts 0, 1, 2 and 10, for a failed read and for an exception. A later read that works delivers the reminder (dod)."
  - "A3 [R4] The other tests of ReminderWorkerTest and ReminderSchedulerTest pass. The only change to ReminderSchedulerTest is the new argument of the runner (dod)."
  - "A4 [R4] Attempt evidence holds both flows of verify-schedule on the candidate APK, with their files unchanged: exit 0, each row Met, each video at most 120 s. The skill covers ReminderWorker.kt. The flows show the Schedule screen and run no reminder (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. In that commit AppReminderSchedulePort answers true and the runner does not ask it. The tests of A1 and A2 fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.schedule.*"
dod_exit: 0
dod_assert: ReminderWorkerTest passes - a reminder without its inspection closes silently, and an unreadable schedule is retried. The other tests of the package pass. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the due date is not compared (A1); the property and the type are not compared (A1); a schedule that cannot be read counts as due (A2); an exception of the read is passed on (A2); a failed read closes the reminder at attempt 2 (A2); the close has the cause of a failure (A1); the schedule is read after the notification was prepared (A1); a close that was not written counts as a success (A1)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-schedule/SKILL.md to the squash merge commit of this card. IF a covered path of the skill differs between the candidate of the runs and that commit, THEN leave the Sync commit and report it.
---

# T5-RESTORE-REMINDERS

## Deliverable
`ReminderSchedulePort` in `ReminderWorker.kt`, and its form that reads the schedule of the app. The runner asks it before each delivery.

## Why
The restore leaves the reminders in WorkManager as they are. So a reminder of the replaced data can show for a property that the backup does not hold, or with a date that is no longer right.
The same happens without a restore, after a new inspection moved the due date. One check at the delivery covers both.

## Decisions
- The check runs at the delivery and not in the restore. If WorkManager still holds the cancelled work, the scheduler closes the receipt at the next request (RETAINED_WORK_CANCELLED). So a restore that cancels all planned work would take away for good the reminders that are still right.
- The check runs after the check of the permission. Without the permission nothing shows, and the reminder ends as PERMISSION_BLOCKED, as today. A new request plans a new delivery only when the permission is there, and that delivery reads the schedule.
- A closed reminder ends the work with SUCCESS, because nothing failed.
- A failed read never closes the reminder. The scheduler answers each new request for a closed reminder with OCCURRENCE_CLOSED, so a close would lose a right reminder for good. Maintenance is the state of a restore that is not finished, and it can last until a later start. WorkManager makes the time between two attempts longer. A failed preparation still ends as before. The work has one count, so failed reads raise it for the other failures too.
- The scheduler answers a new request for a closed reminder with OCCURRENCE_CLOSED. So IF a later restore brings back exactly that due date, THEN its reminder does not show again.

## Device check (A4)
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the debug APK of the candidate with the build command of verify-main-screen, Launch. Copy it to a new directory outside every worktree.
3. Run each command of verify-schedule, Drive, each with a new output directory. Look at each picture.
4. Record in Attempt evidence the emulator serial, the API level, the APK sha256, each output row and each exit code.
Use no physical phone. One emulator check runs at a time.

## Not proven
- The wiring in `doWork` on a phone. A unit test cannot run a Worker here, and the compiler checks only the types. The card that connects the reminders takes that evidence with its emulator check.
- A new time zone table of Android that moves a due date by an hour. Then the planned reminder does not show.
- The time between the request for a restore and the next start. The worker then reads the data that the restore will replace. So the card that calls the swap ends the process directly after the request stands.

## Order
Before the Restore page, and before the card that connects the reminders. Today no user can plan a reminder. T5-BACKUP-SERVICE names `ReminderWorker.kt` in its sweep and does not change it. No other open card names one of the three files.
T4-SCHEDULE-FIRST-INSPECTION and T4-SCHEDULE-BUTTON-SIZE also set the Sync commit of verify-schedule in their closing commits. This card runs beside neither of them, in any order.

## Drafting evidence
R3 and A2 changed on 2026-12-25 after the start check. The prototype has the old rule: its form of the failed read, its test of A2 and the mutant runs for A2 below are no evidence for this card. With the new rule the start check estimates 95 of 120 lines, not compiled.
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler and TestNG, without Gradle, on 5ab40d30. The other classes of the app came from a Gradle build of the same day.
- RED, the stub of A5: the tests of A1 and A2 failed on an assertion, and the 15 other tests of ReminderWorkerTest passed.
- GREEN, the prototype: 17 of 17 tests of ReminderWorkerTest passed.
- Mutants: 7 of 7 failed a named test, and the unchanged control passed.
- Not run: ReminderSchedulerTest, which compiles but needs the Android stubs of Gradle, and the `dod_command`.

## Size estimate
A prototype changes 85 lines by `git diff --numstat`, added/deleted: `ReminderWorker.kt` 40/0, `ReminderWorkerTest.kt` 42/1, `ReminderSchedulerTest.kt` 1/1.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReminderWorkerTest`: `a reminder whose inspection is gone or has another due date closes without a notification` | Pass. M1 to M4 and M10 to M14 fail it. |
| A2 | `ReminderWorkerTest`: `a schedule that cannot be read is retried at every attempt without a notification` | Pass. M5 to M9, M11, M12 and M15 fail it. |
| A3 | The `dod_command` on the implementation 634209ef0 | Exit 0, 186 tests, 0 failed, 0 skipped: `ReminderWorkerTest` 17, `ReminderSchedulerTest` 39. The diff of `ReminderSchedulerTest` is one line, the new argument. |
| A4 | The device check below, with the debug APK of 634209ef0 | Both flows exit 0, all 18 rows Met. |
| A5 | The `dod_command` on the test commit a324cefd8, with the stub | Exit 1, 186 tests, 2 failed: the tests of A1 and A2, each on an assertion. |

The messages of the RED run (`java.lang.AssertionError`):
- A1: `no property expected [(TERMINAL, OCCURRENCE_SUPERSEDED)] but found [(DELIVERED, null)]`
- A2: `0 expected [(RETRY, RETRYABLE)] but found [(SUCCESS, DELIVERED)]`. The 0 is the attempt.

After the RED run, 634209ef0 added one assertion to the test of A1: without the permission, the worker does not use the schedule. M14 fails it.

### Device check
Two runs on 2026-12-25, from 08:54 to 09:00 UTC, on emulator-5580 with API 35. No phone was used.
Both used the APK built from 634209ef0, sha256 `92aab3918261b4620f1cefc02b2d894452b179e2e63400e9c20790df35001945`. The driver found the same bytes installed in each run.
schedule1 is `scripts/ui-verify-schedule.ps1`, and banners1 is `scripts/ui-verify-schedule-banners.ps1`. Each ended with exit code 0. The files of the skill are unchanged.
The hash is of the picture or the video of the row. Each picture was looked at and shows what its row states. The captures are outside every checkout.
The flows show the Schedule screen with fixtures. They run no reminder.

| Run | Row | sha256 | Verdict |
|---|---|---|---|
| schedule1 | list | `165fa4d5e9049bd669e69dc1e209e1bf479c35f250a505bd77c56951620b32b4` | Met |
| schedule1 | route | `cb19e924836fb773b4206b9c2bc5caec7eb180a9de2649c4e71b079550c2bc7e` | Met |
| schedule1 | route-2 | `9b397d29b4bf5e505a729cc900dddc2cdd22ecf2fa1d0647d87d3e28f1548dae` | Met |
| schedule1 | back | `f7f3f40b88b18df581d2d7aff4a3d2ff386ca4bf0cdbeee0200a15357030f5bd` | Met |
| schedule1 | empty | `97aa270fa808d1a52c9ffff98cb5468b9a2f9150fcde52bc067fa036d19cfcd3` | Met |
| schedule1 | negative | `97aa270fa808d1a52c9ffff98cb5468b9a2f9150fcde52bc067fa036d19cfcd3` | Met |
| schedule1 | next | `6df0ebfa3a52a5780fee0bdea2cd18436a9db1a84f61682802c527a815461bca` | Met |
| schedule1 | system-back | `dc4f460900e7137173b715b2bdf2fb40b79e1e7938ee3c3c8370561cdfa059f1` | Met |
| schedule1 | video, 52.5 s | `b1c7af3481c4243b820df9970fd91ecf4f6d16cce7ea0d9fd4a222ca0770be12` | Met |
| banners1 | permission | `897da0ad18506a2708670b1f86d1b9148eab8556d16bfdd705892a4a2d90879d` | Met |
| banners1 | settings | `f997497ccf8d8b6b6cdf2489aba2f91b3d0f90bb43d1ba62fc6e9baef6e81d8a` | Met |
| banners1 | no-retry | `937c6118f5cef2a718d1ff7f1bcc0a1c86222e9a4375f8bd6680a6f1332f941c` | Met |
| banners1 | retry-1 | `47dae3bf25e89513ae96b01431c726d5b13024bca2dc7dfcb1bc4d9612d8a39d` | Met |
| banners1 | retry-2 | `ce745160b550e521b44402eb1db1ec5472be30558c5cf31e32372295c15dcf9c` | Met |
| banners1 | negative | `ce745160b550e521b44402eb1db1ec5472be30558c5cf31e32372295c15dcf9c` | Met |
| banners1 | retry-row | `734391f0cf4a4c7e04f36207a9a5f429c22cdfad26caef2010a69dadda75584a` | Met |
| banners1 | retry-3 | `3f952774220b0e85476d0a63b3b7c52598af15156f4932d988e952d4bbd3085d` | Met |
| banners1 | video, 64.7 s | `22aba109de6b32e571b31a8689c34c95e3b72687b2ff4670cc78c84b6eeae1b8` | Met |

Before and after each run, nothing listened on 5037, 5580 or 5581, and no adb, emulator or qemu process ran. The last line of each run was `job: 0 left`.
The processes of each run had the Windows priority AboveNormal.

### Mutants
Mutants of `ReminderWorker.kt` on 634209ef0, all in one Gradle run, each in a copy of its own. The unchanged copy passed its 17 tests. Each mutant fails a named test:
- The comparison: M1 without the due date, M2 without the property and the type, M3 without the property, M4 without the type.
- The failed read: M5 it counts as due, M6 it counts as gone, M7 an exception is passed on, M8 an error such as `LinkageError` is passed on, M9 it closes the reminder at attempt 2, M15 the log record says that no retry follows.
- The close: M10 it has the cause of a failure, M12 a receipt that was not written counts as recorded, M13 the answer of the schedule is ignored.
- The order: M11 the schedule is read after the notification was prepared, M14 it is read before the permission.

No mutant ran for the `else` branch of `settle`. It is the old branch of `close`: another run changed the receipt first, so this run ends with FAILURE.
No test runs the wiring in `doWork` (section Not proven).

Size by `git diff --numstat`, the card file not counted: 114 lines, `ReminderWorker.kt` 51/3, `ReminderWorkerTest.kt` 57/1, `ReminderSchedulerTest.kt` 1/1.
