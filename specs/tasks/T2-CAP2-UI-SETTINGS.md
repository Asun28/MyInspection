---
id: T2-CAP2-UI-SETTINGS
title: Settings shows the row Photo quality, which opens the page where the user chooses the quality of new photos
status: todo
depends_on: [T2-CAP2-UI-BAR]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/navigation/FieldLedgerNavigationBarTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-SETTINGS.md
plan_ref: plans/capture-2.md
sweep: "git grep on 059d8eae under android/app/src (2026-12-24): PhotoQualitySettingsSection and PhotoQualityPreferenceStore.from have no caller. AppNavigation.kt declares SETTINGS_ROOT, and AppHost.kt alone draws it. The text Not available in this version stands in AppHost.kt and in the rows schedule and settings of the flow."
requirements:
  - R1. WHILE Settings is on top, AppHost shall show one row with the label Photo quality in place of the text Not available in this version.
  - R2. WHEN the user taps the row, AppHost shall push the page QUALITY_SETTINGS with the title Photo quality and without the navigation bar.
  - R3. The page shall show PhotoQualitySettingsSection on the stored choice, 16dp from both edges, and scroll when it does not fit.
  - R4. WHEN the user goes Back on the page, AppHost shall show Settings again.
  - R5. WHEN the user opens the page again after a choice, the page shall show that choice.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A row whose page does not exist, or a disabled row
  - A change to PhotoQualitySettings.kt
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The rows Backup, Defaults, Theme and each other row of the route table: the card of each page adds its own row"
  - "The choice of the PDF quality: the card that gives it a stored value adds it to this page and renames the row and the page to Photo and PDF quality"
  - "A shared row component FieldLedgerSettingsRow, and the icon and the trailing sign of a row: the card that adds a second row. The app has no asset for either, and each asset needs its row in docs/LICENSE-POLICY.md"
  - "The segmented control that context/DESIGN.md asks for when all labels fit. The merged section has the radio rows of the large text size. This rule and the icon stay open until the design sign-off of the page"
  - "The effect of the choice on a photo: no screen takes a photo through the photo pipeline yet"
  - "The top bar with Back, the page transition and the focus: the one later card for all pages that T2-CAP2-UI-HOST names"
acceptance:
  - "A1 [R2] FieldLedgerNavigationBarTest - the page has the title Photo quality and shows no navigation bar (dod)."
  - "A2 [R1][R2] The root of Settings is one ListItem whose whole area takes the tap with the role button. Its label is the title of the page, and the tap pushes that page (reviewer-verified against the diff)."
  - "A3 [R3] The page hosts PhotoQualitySettingsSection on PhotoQualityPreferenceStore.from, in a vertical scroll with 16dp at both sides (reviewer-verified against the diff)."
  - "A4 [R1][R2][R4][R5] Attempt evidence holds the run of section Device check on the candidate APK: exit 0, with the row settings and, for each of two choices, the rows quality and left Met. Each choice is an option that was not chosen before it. After each one the flow opens the page again and stops with an error unless that option alone is checked among the four and the title is exactly Photo quality (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and the page QUALITY_SETTINGS with an empty title, the navigation bar and an empty branch in AppHost. A1 fails on its assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: FieldLedgerNavigationBarTest passes - the page of the photo quality has its title and shows no navigation bar, and the three root pages still show it. AppNavigationTest passes unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the page shows the navigation bar (A1); the page has the title Settings (A1)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card.
---

# T2-CAP2-UI-SETTINGS

## Deliverable
The first row and the first page of Settings.
Changed: `AppPage`, two branches of `AppHost`, one test, the flow and its skill.
Replaced: the text `Not available in this version` on Settings. This card does not change the page Schedule.

## Why
- Settings has no content today. The Backup page needs a Settings page that opens it.
- `PhotoQualitySettingsSection` is merged since PR 30, and no page shows it. It is the only page of the Settings route table in `context/DESIGN.md` whose content exists.
- T2-CAP2-UI-BAR (R5) settles what a root without content shows, so a root without a row would change nothing.

## Rules of context/DESIGN.md
| Rule | This card |
|---|---|
| Route table: the quality row pushes `QUALITY_SETTINGS`, and Back pops. The table calls it `Photo and PDF quality`. The owner ruled on 2026-12-24 that it says `Photo quality` until a PDF choice exists | R1, R2, R4 |
| Page inventory: `QUALITY_SETTINGS` hides the navigation bar | R2 |
| `settings-row`: a `ListItem` of at least 56dp, one merged node that opens one route | A2. A Material `ListItem` with one line is 56dp high |
| `settings-row`: icon and trailing sign | Not in this card, see `non_goals` |
| Photo quality is a segmented control, and a radio group at 200% text | Not in this card. The merged section shows the radio group at every size |

## Design notes
- The label of the row and the title of the page are one string, `AppPage.QUALITY_SETTINGS.title`.
- The page holds only the photo half today. The section names itself `New photo quality`, so the page does not say that a PDF choice exists.
- The section reads one preference while it composes, as it was merged. This card does not change that.
- The next page adds its own `ListItem` and its own `AppPage`. With two rows, that card can take the shared row out.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`.
4. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The flow, between the rows `schedule` and `demo`:
- `settings`: the one row is seen, the bar is there, and the old text is gone.
- Tap the row. The emulator keeps its data, so the flow reads the choice first. It then takes two of `Low`, `High` and `Medium` that are not chosen, one after the other. So a page that always opens on one option fails.
- `quality-<choice>`: the title stands above `New photo quality`, and the bar is gone.
- System Back. `left-<choice>`: Settings shows its one row and the bar again.
- Open the page again. The tapped option is the only checked one of the four, and one text is exactly `Photo quality`. If not, the flow stops with an error.
- The function `Chosen` of the flow finds the options by their exact text and by `checkable`. Compose reports a chosen radio row as not clickable, so `Control` of the driver does not find it.

The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.

The drafter ran no emulator, so the changed rows are untested. The lane may correct a step or a wait of the flow. It does not drop a row or weaken a check.
A recording ends after 180 s. IF the run takes longer, THEN the lane moves the rows `quality` and `left` to a part of their own and says so in the skill.
Each part has its own `-Ready` text that the start screen shows, for this part `Settings`, and a `Mark` before its last tap. Without a `Mark` the driver reports the video as not verified.
IF a merged card has split the flow into parts by then, THEN the lane keeps each part and runs each one.

## Order
This card can start at once.
- T2-CAP2-UI-PROPERTY-CREATE, -PROPERTY-HUB, -SETUP and -CAPTURE-ROOMS change `AppHost.kt`, `AppNavigation.kt`, the flow and the skill. T2-CAP2-UI-PROPERTY-DRAFT-FIRST changes `AppHost.kt`. T4-SCHEDULE-PAGE changes all four.
- So this card runs beside none of these six, in either order. It is small, so it goes first where the choice is free.
- It shares no file with T4-SCHEDULE-READ or T4-SCHEDULE-RETRYABLE-RETRY.
- T2-CAPTURE-UI and T7-SMOKE-POLISH list folders that hold these files. This card runs beside neither.

## Size estimate
A prototype on 059d8eae changes 39 lines: `AppHost.kt` 18, `AppNavigation.kt` 1, `FieldLedgerNavigationBarTest.kt` 7, `ui-verify-main-screen.ps1` 9, `SKILL.md` 4.
The budget is the owner limit of 2026-12-22: 120 lines by `git diff --numstat`, the card file not counted.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
2026-12-24, on 059d8eae with this prototype: `:app` compiles, and the navigation tests pass (FieldLedgerNavigationBarTest 4, AppNavigationTest 7). On made-up dumps, with the lookup functions of the driver, the check of the choice passes for a page that stores it, from each of the four first choices. It fails for a page that ignores the tap, opens on one fixed option, or shows two or no checked options. No emulator run and no RED run.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the navigation package passes.

## Attempt evidence
The RED commit is `079973a6`. The app code, the flow and the skill are in `de2188a2`. Later commits change only this card file.
The size is 38 changed lines by `git diff --numstat`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `the page of the photo quality has its title and shows no bar` | passed |
| A2, A3 | The diff of `AppHost.kt`; the measured bounds below | for the reviewer |
| A4 | Device check, part 1 | exit 0, every row Met |
| A5 | The RED run below | exit 1 |

GREEN with the files of `de2188a2`, 2026-12-23T23:38Z, the navigation tests and the APK in one Gradle run: exit 0, 11 tests, 0 failures. `aidlc card attempt` ran the DoD again on the committed candidate.
On `de2188a2`, `scripts/selftest.ps1 -Only 1,7` ended with exit 0: `[SELFTEST-ONLY-PASS] gates=1,7`.
A search of the test folders found no test outside `allow_paths` that pins `AppHost` or the text of Settings. `PhotoStreamingWiringTest` reads `PhotoQualitySettings.kt`, which this card does not change.

### RED (A5)
At `079973a6`, 2026-12-23T23:34Z, the DoD: exit 1, 11 tests, 2 failures, both on assertions.
A1 expected `Photo quality` and found an empty title. The test of the pages with the bar expected four pages and found `QUALITY_SETTINGS` as a fifth.

### Mutants and guard sweep (R4)
Each mutant ran alone with `--rerun` on `de2188a2`, because the test class also reads `FieldLedgerNavigationBar.kt`. The file was restored after each one.

| Mutant | Run | Failed item |
|---|---|---|
| the page shows the navigation bar | exit 1, 2 of 11 tests fail | A1, `Expected value to be false`; also the test of the pages with the bar |
| the page has the title Settings | exit 1, 1 of 11 tests fails | A1, `expected [Photo quality] but found [Settings]` |

The app code adds no other guard. The flow adds one: the check that the tapped option alone is checked.
On made-up dumps, from each of the four first choices, it passes for a page that stores the choice. It stops for a page that ignores the tap, always opens on High or on Low, or shows two or no checked options.

### Device check (A4)
Serial `emulator-5580`, headless, API 35. The candidate APK has the sha256 `6cbcf99b4cb89ab2e22dc2bd206549ca4f496d2c12b0ab23fd095c428002b01f`. It was built from the files of `de2188a2`.
Before the run the stored choice was neither `Low` nor `High`, so the flow took these two.

Part 1, 2026-12-23T23:40Z, driver exit code 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `a7db7cdd1691f6a5182ea070ec98c731eeac0b6b9a72f984aff959f9f895bf82` | Met |
| schedule | seen:Not available in this version, once:Properties, once:Settings, no:Open the skeleton demo | seen:Not available in this version=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `fff5353a315f23b7cdd153b7ba02dced7ae6426db0087113e77709c451efddfa` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `93b76b56467ed33345fdf4948a0265d717bba71e667c296c192c7a62d9ba503d` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `b614d8e43b949fd6bec95885f76cbfdf384b8b5d0398f919ae4d566921901776` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `93b76b56467ed33345fdf4948a0265d717bba71e667c296c192c7a62d9ba503d` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `b6b264b508b10f31fd1ac7cb8be966982aafc5e42d630446780979bfb5f54931` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `93b76b56467ed33345fdf4948a0265d717bba71e667c296c192c7a62d9ba503d` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `632a24f3dc8bf749e65f42b2467f5ba95ff1adf1375757049973d44a8e949741` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `44217293b25c0c4c579ef0cf5a2bc7983647096a129f967192917d72f2f6a99e` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `632a24f3dc8bf749e65f42b2467f5ba95ff1adf1375757049973d44a8e949741` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `632a24f3dc8bf749e65f42b2467f5ba95ff1adf1375757049973d44a8e949741` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `ee8e3b3aca3f0dd9dabe4e290efc41f9362ba1cf43fb10bc66dd2f8dfe5a593a` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `7492312ebd9776d87d90ab27f05831fdba383ef1a6d12b86fbcedb149fb01ad8` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `8bde8e5084dc2676b9f1d60ac2b60911498a60a3544ab918e0ce40e6b9506257` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `bb9099879a86391f4eca042824fdf73f4cacfbc9f4dd5ba319a38a0c3921a7b0` | Met |
| video | finished file that lasts to the step-3 tap (163 s) | 173.5 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `d5a1530babd39a6cb5b3e3956f10790ff2b21b099a170258e1e840f7cb50a184` | Met |

The recording lasted 173.5 s of the 180 s limit, on a host at 89% CPU load. The run did not exceed the limit, so the rows stay in part 1.

Part 2, 2026-12-23T23:50Z, driver exit code 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `e500fd4f0968a604b7218a14aa153fa69ae5e21620a33201a46473c31f3441e8` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `d69a9bebeb71837ea855ab57f4d63ea946355bad992ec2f2415b846d4424d9b2` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `de0fbd85e7917ec3b0a4e6b0beda05dd2b50b24de8471a6f459737ffc9db50ea` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `b4f88bede44e97ba830d26ec91b43829fa79700cffddc34e22b2a7a4ed0784bf` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `0b323f99076afe46b9a99f22926ecf2ebc0240184d39c40d702195aaf079284f` | Met |
| large | seen:1 Rimu Road 349413669, seen:Cancel, seen:Save property | seen:1 Rimu Road 349413669=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `7a3ac90620505a3eb5cbce1a41d3d1c448b34f9d4d654bf1189b363788183cfe` | Met |
| saved | once:1 Rimu Road 349413669, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349413669=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `117bb4d4c46e69593100cdee7fc74fb73d47f71fd0ff2e0a4ef0fd632eb3a2e6` | Met |
| hub | above:Property|1 Rimu Road 349413669, seen:Rental, seen:Not a boarding house, seen:Inspections are not available in this version., seen:Schedule, no:Open property | above:Property|1 Rimu Road 349413669=True, seen:Rental=True, seen:Not a boarding house=True, seen:Inspections are not available in this version.=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `d9e9d0e4dec909a24b26191d6df996bf176d34c54bd65e882eceb6b6cc08e0d8` | Met |
| list | seen:1 Rimu Road 349413669, seen:Open property, seen:Add property, no:Inspections are not | seen:1 Rimu Road 349413669=True, seen:Open property=True, seen:Add property=True, no:Inspections are not=True | list.png sha256 `ac0147b64ff5b6437ae058fcf219cd13a85a1457a07722f4a2e40b0334358fee` | Met |
| video | finished file that lasts to the list tap (140.7 s) | 148.9 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `b51c139b18d63c0e2c5072cd0f24d693a9ff94cd13915572fbd2b577ce5696c2` | Met |

Two more driver runs on the same APK used flows of the lane that are not in this change. Both ended with exit 0.
- The row of Settings is 56dp high and as wide as the screen. Each option is 56dp high. The content of the page starts 16dp from both edges.
- A font scale of 2 created the activity again on the open page. The page stayed open with `High` still chosen, and system Back led to Settings with the bar.
- In landscape with font scale 2 the page does not fit. It scrolls to `Extra High`, and the title stays in place.

Each picture was looked at. Each shows the page that its row names.
The emulator and the driver of each run had the Windows priority AboveNormal, as docs/LESSONS.md describes.
Not shown on a device: TalkBack, a restart of the process, and a physical phone.
