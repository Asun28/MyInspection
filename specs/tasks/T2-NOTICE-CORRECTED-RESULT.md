---
id: T2-NOTICE-CORRECTED-RESULT
title: A recorded notice shows each earlier delivery record with its own compliance result and the time of its correction
status: merged
depends_on: [T2-NOTICE-RECORDED-RESULT, T2-NOTICE-CORRECTION-CORE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/notice/NoticeScreens.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/notice/NoticeRecordedTest.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/NoticeVerification.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeVerificationTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeScrollVerificationTest.kt
  - specs/tasks/T2-NOTICE-CORRECTED-RESULT.md
plan_ref: plans/notice-follow-ups.md
sweep: "git grep under android/ on 04b0f735 with the prototypes of the cards before this one, for The record remains unchanged, NoticeComposeUi( and the host index. NoticeScreens.kt holds the sentence once and no test reads it. NoticeScrollVerificationTest reads the whole index; NoticeVerificationTest reads its last four names, which stay."
requirements:
  - R1. WHILE the status is RECORDED, the screen shall show one line for each entry of earlierDeliveries, in the given order, below its actions and above Notice preview.
  - R2. Each line shall read Earlier record, the method name, the delivery time, Compliance with Pass or Fail of that record, and Corrected with the time of its correction, both times with deliveryTimeText in the zone of the clock.
  - R3. WHILE the status is not RECORDED, the screen shall show no such line.
  - R4. The correction text above Review inspection time shall read "Review the inspection time before relying on this notice." and not claim that the record is unchanged.
  - R5. The debug host shall list Notice corrected directly after Notice copied. It holds a current Letter record that passed and one earlier SMS record that failed.
forbid:
  - A change under android/core/, to a frozen path or to context/DESIGN.md
  - A line, a colour or an action that hides or dismisses an earlier record
  - A new dependency
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK committed or written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The action that corrects a delivery: T2-NOTICE-CORRECTION-FORM"
  - "The notice list. Its row shows the current delivery that the state holder gives it."
  - "The state holder. No page opens this screen yet (issue 656)."
acceptance:
  - "A1 [R1][R2] NoticeRecordedTest - a failed Email record and an earlier passed SMS record give their two lines in the given order, for example Earlier record: Email, 22 Dec 2026, 14:05. Compliance: Fail. Corrected: 27 Dec 2026, 09:15. (dod)."
  - "A2 [R3] NoticeRecordedTest - each of the four other statuses gives no line for the same state (dod)."
  - "A3 [R5] NoticeVerificationTest and NoticeScrollVerificationTest - Notice corrected holds the two records of R5, and the index lists it directly after Notice copied (dod)."
  - "A4 [R1][R4] The lines stand below Done and outside the status panel group. The sentence The record remains unchanged. is gone (reviewer-verified against the diff)."
  - "A5 [R1][R2] Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0, every row Met (reviewer-verified against the diff)."
  - "A6 RED first - with the test changes on the base of this card, the DoD exits 1 with Unresolved reference 'earlierDeliveryTexts'. Attempt evidence holds the exit code and the line."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.notice.*" --tests "nz.myinspection.app.verification.NoticeVerificationTest" --tests "nz.myinspection.app.verification.NoticeScrollVerificationTest"
dod_exit: 0
dod_assert: The main and debug sources of :app compile, and every test of the named package and classes passes. Each replaced delivery reads its method, its time, its own result and the time of its correction, on a recorded notice only. It runs no device.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the earlier lines show in every status (each earlier delivery reads); the fixture holds a passed first record (Notice corrected passes); the result of an earlier record is reversed (each earlier delivery reads); the correction time is the delivery time (each earlier delivery reads).
doc_sync: None after merge.
---

# T2-NOTICE-CORRECTED-RESULT

## Deliverable
A recorded notice that was corrected shows its current delivery as today. Each earlier record stands in one line below the actions.
Example: `Earlier record: Text message (SMS), 22 Dec 2026, 09:00. Compliance: Fail. Corrected: 22 Dec 2026, 10:00.`

## Why
Issue #746. A correction must not hide what was recorded first, above all when it turns a failed check into a passed one.
`context/DESIGN.md:1828` states: "Fail remains visible and cannot be dismissed".

## Design notes
- This card runs before T2-NOTICE-CORRECTION-FORM. So no build lets a user correct a record without a view of the earlier one.
- The status panel does not change. Its two lines are one screen reader stop, and a long history would make that stop long.
- The lines stand below the actions, so a second correction does not move `Done`.
- `The record remains unchanged.` goes away. After a saved correction with a failed check it reads as if the save had failed.
- `NoticeVerificationTest` reads the last four names of the index. The new scenario stands before them.

## Device check (A5)
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. Build the candidate debug APK: `cmd /c android\gradlew.bat -p android --offline --no-daemon -q :app:assembleDebug`.
3. Write the flow below to `flow.ps1` in a new directory outside every worktree. It is not committed.
4. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow <flow.ps1>`.
5. Look at the screenshots. Record the serial, API level, APK sha256, each output row and the exit code.

```powershell
Tap 'Notice corrected'; Row 'corrected' 'has:Last event: Opened Notice corrected', 'above:Delivery: Letter, 21 Dec 2026, 14:00|Compliance check: Pass', 'above:Compliance check: Pass|Done', 'above:Done|Earlier record: Text message (SMS), 22 Dec 2026, 09:00. Compliance: Fail.', 'above:Earlier record|Notice preview', 'once:Earlier record'
Tap 'Back'; Tap 'Notice recorded'; Row 'recorded' 'has:Last event: Opened Notice recorded', 'no:Earlier record', 'no:The record remains unchanged', 'has:Review the inspection time before relying'
```

The drafter ran no emulator, so this flow is untested on a device. The lane may correct a step or a coordinate. It does not drop a row.

## Order
- T2-NOTICE-UI-VERIFY covers `NoticeScreens.kt` and `NoticeVerification.kt` with a Sync commit. It depends on this card. IF it merged first, THEN the lane stops before ship and asks the owner.
- T5-CLEAR-CONTACT-FIXTURE (todo) changes the same expected index in `NoticeScrollVerificationTest.kt`. The later of the two cards adds its name to the list that is then on master.

## Drafting evidence
Runs of 2026-12-23 in a scratch worktree on 04b0f735, with the prototypes of the earlier cards applied. The `dod_command` ran through cmd.exe.
- RED, the tests of this card on its base: exit 1 after 66 s, Unresolved reference 'earlierDeliveryTexts'.
- GREEN, the prototype: exit 0 after 58 s.
- Mutants: 4 of 4 failed their named test.

## Size estimate
A prototype on the prototypes of the cards before this one changes 43 lines by `git diff --numstat`, added/deleted: `NoticeVerification.kt` 7/0, `NoticeScreens.kt` 12/1, `NoticeRecordedTest.kt` 11/0, `NoticeScrollVerificationTest.kt` 1/1, `NoticeVerificationTest.kt` 10/0.
The budget of 120 is the stop limit of the owner. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.
