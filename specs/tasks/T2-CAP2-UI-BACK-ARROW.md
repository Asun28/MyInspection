---
id: T2-CAP2-UI-BACK-ARROW
title: The pages Photo quality, Property and Skeleton demo have a Back arrow that names the page below, and Photo quality has one title
status: todo
depends_on: [T4-SCHEDULE-FIRST-INSPECTION]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/FieldLedgerTopAppBar.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/settings/media/PhotoQualitySettings.kt
  - android/app/src/test/kotlin/nz/myinspection/app/navigation/AppNavigationTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-BACK-ARROW.md
plan_ref: plans/capture-2.md
requirements:
  - R1. WHILE PROPERTY_HUB, QUALITY_SETTINGS or SKELETON is on top, AppHost shall show a Back arrow before the title.
  - R2. WHEN the user taps the arrow, AppHost shall show the page below, with the same call as its BackHandler.
  - R3. The accessible name and the tooltip of the arrow shall be Back to, a blank and the title of the page below.
  - R4. The button of the arrow shall be 48dp wide and high, and its symbol shall point the other way in a right-to-left layout.
  - R5. The three root pages, Add property, New inspection and Inspection shall show no Back arrow.
  - R6. The title of each page shall stay a heading, and a long title shall wrap in full.
  - R7. The page Photo quality shall have one title, the one in the bar. The line that starts with Applies only to photos saved after this change shall stay.
forbid:
  - A new dependency, an icon library, or a file under res/
  - A line limit, a fixed height or a shorter form of a title
  - A change to the page stacks, to the exit guard of Add property, to a page title or to context/DESIGN.md
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Page transitions, the focus after a push or a pop, the state SCROLLED, trailing actions and an overflow: the later card that plans/capture-2.md names"
  - "The address as the title of the property page, which HUB_STATIC of context/DESIGN.md asks for: the same later card"
  - "The answers that the skeleton demo loses when it closes. System Back drops them today, and the demo goes with a later card"
  - "The bar of a page that later cards add. A page has no arrow until its entry in AppPage says so"
acceptance:
  - "A1 [R3][R4][R5] AppNavigationTest, the Back arrow names the page below, and a root page and a page with its own Cancel have none - the names for Photo quality, for a property opened from Schedule, for the demo, and for a page two levels above the root; none for the three root pages, Add property, New inspection and Inspection; the symbol mirrors (dod)."
  - "A2 [R1][R2][R3][R4][R6][R7] The DoD reads three sources without their comments. The host draws the bar with backLabel and pops on a tap, and draws no other title. The bar holds a named button of 48dp and a tooltip with the same name. Its row and its title are those of section Bar, without regard to white space, so the title is a heading without a line limit and without a fixed height. Photo quality holds no second title and keeps its line (dod)."
  - "A3 [R1][R2][R3][R4][R5][R7] Attempt evidence holds each part of the main screen flow that the skill names, on the candidate APK: exit 0, each row Met. The flow stops with an error unless the arrows of Photo quality, Property and Skeleton demo are seen, have their names and are at least 48dp wide and high at the density of the device. It taps the first two, and each opens the page below. System Back does the same on both pages. It also stops when Add property has an arrow (reviewer-verified against the diff)."
  - "A4 [R1][R6] Attempt evidence states for the pictures of Photo quality, Property and the demo whether the arrow and the title are whole and beside each other. No title of the app needs two lines on this emulator, so the wrap is checked in the source only (reviewer-verified against the diff)."
  - "A5 Attempt evidence holds scripts/selftest.ps1 -Only 1,7 on the candidate with exit 0."
  - "A6 RED first - one DoD run on the test commit exits 1. That commit holds the new test, a backLabel that returns null and a backSymbol without autoMirror. The run prints [DOD-FAIL] the host does not draw the bar with the Back arrow, and the test of A1 fails on its assertion. Part 1 of the candidate flow on the base APK exits 2 or stops with an error. Attempt evidence holds the three."
dod_command: node -e "const fs=require('fs'),d='android/app/src/main/kotlin/nz/myinspection/app/',read=p=>{try{return fs.readFileSync(d+p,'utf8').replace(/[/][*][^]*?[*][/]/g,' ').replace(/[/][/].*/g,' ').replace(/[^!-~]+/g,' ')}catch(e){return ''}},w=s=>s.replace(/ /g,'').replace(/,[)]/g,')'),h=read('navigation/AppHost.kt'),b=read('navigation/FieldLedgerTopAppBar.kt'),q=read('feature/settings/media/PhotoQualitySettings.kt'),bad=[[w(h).split('FieldLedgerTopAppBar(page.title,navigation.backLabel){go(navigation.pop())}when(page){').length===2,'the host does not draw the bar with the Back arrow'],[h.split('page.title').length===2,'the host draws a second title'],[b.includes('IconButton(onBack, Modifier.size(48.dp)) { Icon(backSymbol, contentDescription = backLabel) }'),'the arrow is not a named button of 48dp'],[b.includes('PlainTooltip { Text(backLabel) }'),'the tooltip does not say the name of the arrow'],[w(b).includes('onBack:()->Unit)=Row(verticalAlignment=Alignment.CenterVertically){if(backLabel!=null)TooltipBox(')&&w(b).includes('contentDescription=backLabel)}}Text(title,Modifier.padding(start=if(backLabel==null)16.dpelse4.dp,top=16.dp,end=16.dp,bottom=16.dp).semantics{heading()},style=MaterialTheme.typography.headlineMedium)}'),'the row or the title is not that of section Bar'],[!q.includes('New photo quality'),'the page Photo quality has a second title'],[q.includes('Applies only to photos saved after this change.'),'the page does not say which photos it changes']].find(x=>!x[0]);console.log(bad?'[DOD-FAIL] '+bad[1]:'[DOD-PASS] the host draws the Back arrow, and the page Photo quality has one title');const g=require('child_process').spawnSync('android\\gradlew.bat',['-p','android','--offline','--no-daemon','--no-watch-fs','-q','--continue','-Pkotlin.compiler.execution.strategy=in-process',':app:testDebugUnitTest','--tests','nz.myinspection.app.navigation.*'],{shell:true,stdio:'inherit'});console.log('[DOD-GRADLE] exit '+g.status);process.exit(bad||g.status!==0?1:0)"
dod_exit: 0
dod_assert: The node check prints one [DOD-PASS] or [DOD-FAIL] line for the bar and the page Photo quality. Then the Gradle run compiles :app and runs the navigation tests, and [DOD-GRADLE] gives its exit code. The command exits 0 only when both pass. It runs no device.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants of the state, each must fail the test of A1 - no name at all; the name of the page on top; the name of the root page in place of the page below; Add property has an arrow; New inspection has an arrow; Inspection has an arrow; a root page has an arrow; Photo quality has none; Property has none; the symbol does not mirror. Mutants of the source, each must make the DoD exit 1 with its [DOD-FAIL] line - the host passes no name; a tap does not pop; the host draws a second title, in two spellings of the call; the button is 40dp; the symbol has no name; the tooltip says Back only; the title is no heading; the title has one line only; the title has a fixed size, in four spellings of the call; the row has a fixed height; the title, the row or the bar stands in a box of a fixed height (three mutants); the second title stays; the line of Photo quality is gone.
sweep: "git grep on 30dc7dee under android/app/src, scripts, .claude, specs and plans for page.title, New photo quality, contentDescription and TopAppBar: AppHost.kt draws every title. New photo quality stands in PhotoQualitySettings.kt, in three rows of the main screen flow and in the merged card T2-CAP2-UI-SETTINGS. No source uses a Material app bar. FieldLedgerNavigationBar.kt holds the only other icon paths."
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card. In the same commit, add to docs/LICENSE-POLICY.md below the row of the navigation bar icons a row for the icon path arrow_back in FieldLedgerTopAppBar.kt - Apache-2.0, Material Design Icons by Google, commit 10ecc14790612ca8fd164e3f4ffe9c16fc50d5b7, src/navigation, covered by the packaged NOTICE.
---

# T2-CAP2-UI-BACK-ARROW

## Deliverable
The first part of the top app bar that `plans/capture-2.md` leaves to a later card (issue #706). It also ends the two almost equal titles of the page `Photo quality`.
- Added: `FieldLedgerTopAppBar.kt` with the bar and the symbol, `AppPage.hasBackArrow` and `AppNavigation.backLabel`.
- Replaced: the title text in `AppHost`, by that bar.
- Removed: the second title, `New photo quality`.
- Changed: the flow and the skill of the main screen.

## Why
`Photo quality` and `Skeleton demo` can be left only with the Back gesture or the system button, and nothing on the screen shows it. `Property` has the navigation bar, but no way back that is named.
`Photo quality` shows two titles, one below the other: `Photo quality` and `New photo quality`. The line below them already says that the choice applies only to photos saved after this change.

## Rules of context/DESIGN.md
| Rule | Line | This card |
|---|---|---|
| `HUB_STATIC` and `PUSH_DETAIL` have Back as the leading action, `ROOT_STATIC` has none | 912 on | The three pages get it, the three roots do not |
| `FULLSCREEN_TASK` has Cancel | 912 on | `Add property` and `New inspection` keep their own Cancel, which asks before it drops an answer. Until the later card brings `FieldLedgerTaskTopAppBar` (line 922), the host draws this bar for them, without an arrow |
| The name is `Back to {parent}`, and a bar icon has a tooltip | 1713, 912 on | Both use `backLabel` |
| The title has heading semantics | 1713 | Kept |
| Code name `FieldLedgerTopAppBar` in `FieldLedgerTopAppBar.kt` | 1636 | Used. The variant type comes with the later card |
| `FieldLedgerTopAppBar` is a `Row` without a fixed height that grows with its title | 243, 245, 914, 1713 | Followed. Owner ruling of 2026-12-24, below |

The owner ruled on 2026-12-24: the bar at the top of a page grows with its title in place of the fixed height of 64dp, so that large text is not cut. The registration commit writes that rule into lines 243, 245, 914 and 1713 of `context/DESIGN.md`. There `Row` replaces the Material `TopAppBar`.
The Material `TopAppBar` has a fixed `expandedHeight` of 64dp by default. Line 1982 asks that labels wrap at 200% text, and a title of two lines at that size needs more than 64dp. Today the title is a plain text that wraps. So the bar is a `Row` with the same padding and the same text style, and no page loses a line. Its padding and one line of the title take 62dp at normal text, as today. Whether the Material bar cuts such a title was not tested.

## Bar
The DoD compares the row and the title of the bar with this text, without regard to white space and comments. The button and the tooltip stand between the two parts. There it compares only `PlainTooltip { Text(backLabel) }` and the line of the `IconButton`, and the spelling and the spaces count. It also compares the call of the host, `FieldLedgerTopAppBar(page.title, navigation.backLabel) { go(navigation.pop()) }`, directly before its `when (page)`.
```kotlin
fun FieldLedgerTopAppBar(title: String, backLabel: String?, onBack: () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    if (backLabel != null) TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(backLabel) } },
        state = rememberTooltipState(),
        modifier = Modifier.padding(start = 4.dp),
    ) {
        IconButton(onBack, Modifier.size(48.dp)) { Icon(backSymbol, contentDescription = backLabel) }
    }
    Text(
        title,
        Modifier.padding(start = if (backLabel == null) 16.dp else 4.dp, top = 16.dp, end = 16.dp, bottom = 16.dp).semantics { heading() },
        style = MaterialTheme.typography.headlineMedium,
    )
}
```
IF a review asks for another row, title, button, tooltip or call of the host, THEN the lane stops and reports, because the `dod_command` holds this text.

## Owner ruling on the second title
The owner ruled on 2026-12-24: the second heading `New photo quality` goes, and only `Photo quality` stays.

## Flow rows
| Row of `scripts/ui-verify-main-screen.ps1` | Change |
|---|---|
| `settings`, `left-<choice>` | System Back stays. `no:Applies only to photos` in place of `no:New photo quality`, so the rows still tell the page from the list |
| `quality-<choice>` | The title stands above `Applies only to photos`, and `New photo quality` is gone |
| after the last `left-<choice>` | System Back stays. Then the flow opens the page once more, and the arrow `Back to Settings` closes it. The tap on `Properties` then fails unless Settings with its navigation bar is there |
| `form` | Stops with an error when `Add property` has an arrow |
| between the two taps on `Open property`, before `hub` | System Back stays. The arrow `Back to Properties` and one more tap on `Open property` follow |
| `demo` | Stops with an error unless the arrow `Back to Properties` is there. System Back still closes the demo |

System Back stays covered on each of the three pages: `left-<choice>`, the second tap on `Open property`, `back` and `returned`. With an open keyboard, system Back closes the keyboard first, and the arrow closes the page at once. The parts from 3 on do not change.
No row of `scripts/ui-verify-schedule*.ps1` changes, and verify-schedule covers none of these files, so its Sync commit stays.
The Sync commit of verify-main-screen moves (`doc_sync`). Its coverage gets the new file.

## Device check (A3, A4)
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build one debug APK on the base and one on the candidate with the build command of verify-main-screen, Launch. Copy each to a new directory outside every worktree.
3. Before: run part 1 of the candidate flow on the base APK. It must not end with exit 0. Its first picture of `Photo quality` is the one before the change.
4. After: run each command of verify-main-screen, Drive, on the candidate APK, each with a new output directory outside every worktree.
5. Look at each picture. Record in Attempt evidence the emulator serial, the API level, both APK sha256, each output row and each exit code.

The drafter ran no emulator. The lane may correct a step or a wait. It does not drop a row or weaken a check.
Part 1 gets one more visit to `Photo quality`, and part 2 one more to the page of the property. IF a part ends with an Unverified video row, THEN the lane stops and reports.
The meta-layer changes are the skill and `scripts/ui-verify-main-screen.ps1` only. So the exemption in `CLAUDE.md` applies: selftest gates 1 and 7, and not the full selftest.

## Skill
The four edits of `.claude/skills/verify-main-screen/SKILL.md`. Each old text stands once in the file, also after the capture cards. The Sync commit stands beside the first one, and each card of a page changes it when it closes. IF `git apply` refuses the file for that, THEN the lane makes the four edits by hand:
1. Coverage: `navigation/FieldLedgerTopAppBar.kt` comes after `navigation/FieldLedgerNavigationBar.kt`.
2. Part 1: after `each time go Back and open the page again` comes `go Back, open it once more, take the Back arrow`.
3. Part 2: after `open the new property, go Back, open it again` comes `take the Back arrow, open it again`.
4. Part 2: after the sentence that names the row of this address comes: Parts 1 and 2 stop with an error unless the Back arrow of `Photo quality`, `Property` and `Skeleton demo` is seen, names the page below and is at least 48dp in size, and unless `Add property` has none.

## Order
- After T4-SCHEDULE-FIRST-INSPECTION, which changes neighbouring lines of the same flow and skill. The prototype stands on a master without it. `OwnRow` stands beside the first change of the flow, so `git apply` refuses the prototype there. The lane makes the same edits on the merged text and keeps `First inspection` in `OwnRow` and in the skill.
- T4-SCHEDULE-BUTTON-SIZE also sets the Sync commit of verify-main-screen in its closing commit. The two cards run one after the other, in either order.
- T2-CAP2-UI-SETUP and T2-CAP2-UI-CAPTURE-ROOMS have merged. The flow has four parts since then, and five after T2-CAP2-UI-PHRASES. This card runs each part that the skill names at its base.
- T2-CAP2-UI-STATUS-BUTTONS and the cards after it, up to T2-CAP2-UI-RESUME-PLACE, change `AppHost.kt`, the flow or the skill. T2-CAP2-UI-PHRASE-RULES changes only the Sync commit of the skill, in its closing commit. This card runs beside none of them, and neither side waits for the other. Both orders give the same text:
  - WHEN one of them has merged before this card, the changes of the prototype in the Kotlin files and in the flow still fit as they are, apart from `OwnRow` above. Only `SKILL.md` conflicts, because both change the same long lines. The lane keeps the merged lines and makes the four edits of section Skill in them.
  - WHEN this card merges first, the lane of the next capture card keeps the four edits of section Skill and makes its own edits in the same lines.
- A page that one of those cards adds has no arrow by default. The capture page names its Back `Save and exit`.

## Size estimate
The prototype on dc7a1815 changes 104 lines by `git diff --numstat`: the new file 52, `AppNavigation.kt` 11, `AppHost.kt` 5, `PhotoQualitySettings.kt` 1, `AppNavigationTest.kt` 13, the flow 16, the skill 6. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
2026-12-24, one Gradle run on 10a4b5f4 with the prototypes of this card, T4-SCHEDULE-FIRST-INSPECTION and T4-SCHEDULE-BUTTON-SIZE together: `:app` compiled, `AppNavigationTest` passed with 9 tests and `FieldLedgerNavigationBarTest` with 4. One more line of the new test was compiled later with the Kotlin compiler alone, and the class passed again.
- Each of the eight mutants of the state failed the test of A1. The mutant without a name and the one without mirroring are the stubs of A6.
- The whole `dod_command` ran under `cmd.exe` with a stub in the place of `gradlew.bat`. On the base it exited 1 with the line of A6, on the prototype 0. Each of the 19 mutants of the source made it exit 1 with the line of its rule. After the check for a second title became stricter, seven of them ran again, among them the two spellings of a second title.
- The flow parsed. Its functions `BackTo` and `Arrow` accepted two forms of a right arrow on made-up dumps. It stopped at another name, the name Back only, 40dp, 42dp at density 480, an arrow under the status bar and one that takes no tap.
- The path data equals the file of the named commit.
- The prototype was then moved to c8d34005, after the merge of T2-CAP2-UI-SETUP. Every main source of :app compiled there with the Kotlin 2.4.10 compiler and the Compose plugin, without Gradle. `AppNavigationTest` passed with 9 tests, and the mutant with an arrow on New inspection failed the test of A1. The node check of the DoD, with the same stub, printed the line of A6 on the base and [DOD-PASS] on the prototype. Since then only the Sync commit of the skill changed in a file of `allow_paths`, up to e20396ef.
- 2026-12-25: the prototype was moved to dc7a1815, which has the page Inspection. The Gradle command of the DoD ended there with exit code 0: `AppNavigationTest` 9 tests and `FieldLedgerNavigationBarTest` 4. On that version all mutants ran again. Each of the 10 mutants of the state, the one with an arrow on Inspection included, fails the test of A1, and so do the stubs of A6 (Kotlin compiler and TestNG, without Gradle). Each of the 19 mutants of the source makes the whole `dod_command` exit 1 with the line of its rule, with a stub in the place of `gradlew.bat`. On the base the command prints the line of A6.
- 2026-12-25: this card and the prototypes of the capture cards up to T2-CAP2-UI-RESUME-PLACE were applied in both orders, on a master without T4-SCHEDULE-FIRST-INSPECTION. The two trees are equal.
- 2026-12-25: the same prototype applies to 30dc7dee without a change, and the whole `dod_command` ended there with exit code 0: the node check prints [DOD-PASS], `AppNavigationTest` has 9 tests and `FieldLedgerNavigationBarTest` 4. The app files that changed between the two commits belong to the backup service. This card changes none of them.
- Not run: the emulator and the selftest.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root. aidlc runs it under `cmd.exe`.
- Expected exit code: 0
- Assertion: see `dod_assert`.
