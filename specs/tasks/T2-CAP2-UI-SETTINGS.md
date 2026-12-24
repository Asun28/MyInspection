---
id: T2-CAP2-UI-SETTINGS
title: Settings shows the row Photo quality, which opens the page where the user chooses the quality of new photos
status: merged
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
