---
id: T2-CAP2-UI-DEFAULTS-RULES
title: DefaultsPage holds the seven settings of the page Defaults with their words, and stores each choice at once
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/settings/defaults/DefaultsPage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/settings/defaults/DefaultsPageTest.kt
  - specs/tasks/T2-CAP2-UI-DEFAULTS-RULES.md
plan_ref: plans/capture-2.md
sweep: "git grep on 356e74ad0 (2027-01-02), android/app/src/main, for DefaultsPage and for CaptureDefaultsStore: the setup page reads the store, and nothing writes it. The card adds two files and changes no caller."
requirements:
  - R1. DEFAULTS_ROWS shall hold the seven settings of the Defaults registry of context/DESIGN.md, with the group, the name, the control and the choices of each, in the order of the registry.
  - R2. WHEN the user makes a choice, DefaultsPage shall show and store it at once and change no other setting. It shall run one write at a time and not store a choice that is stored already.
  - R3. IF a write fails, THEN DefaultsPage shall show the stored value again, give the store that value back and offer a second try.
  - R4. IF the stored settings cannot be read, THEN DefaultsPage shall show and store none and offer a second try.
  - R5. WHEN the user leaves during a write, DefaultsPage shall close after it. A failed write shall keep the page open.
forbid:
  - A change to a frozen path, to CaptureDefaultsStore or to context/DESIGN.md, or a new dependency
  - A first value, a key or a stored form in DefaultsPage.kt. CaptureDefaults in :core stays the authority
  - A type of Android, or a composable function, in DefaultsPage.kt
non_goals:
  - "The page with its controls, its row in Settings, its route and the focus: a page card, not registered, with its emulator run. Until then no page calls this file"
  - "The sentences of the page: the summary below a switch, and the message of a failed read or write. context/DESIGN.md gives none"
  - "The effect of a setting. Each page reads its own setting. Today only the setup page does, for Photo for"
acceptance:
  - "A1 [R1] DefaultsPageTest - the rows are the seven of the registry, with group, name, control and choices. With the first values, and with another value for each setting, each row shows its one stored choice (dod)."
  - "A2 [R2] DefaultsPageTest - from settings without a first value, each of the eighteen choices gives the settings with only its own value changed (dod)."
  - "A3 [R2] DefaultsPageTest - a stored choice starts no write. A new one shows and is written at once, and a second one during this write is not. After it the second choice is written with the first one kept (dod)."
  - "A4 [R3] DefaultsPageTest - after a failed write the page shows the old value, a later read of the store gives it too, and a second try is offered. It writes the same choice. After it nothing is left to try (dod)."
  - "A5 [R4] DefaultsPageTest - after a failed read the page shows nothing, writes nothing and offers a second try. That try reads, offers no other one while it runs, and shows the stored settings. Back during a read closes the page at once (dod)."
  - "A6 [R5] DefaultsPageTest - Back during a write closes the page after it. This also holds for a Back before any other step runs on the main thread. After a failed write the page stays, also when a second try succeeds. A Back after a later failed write closes it (dod)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and stubs: Issues only stores the other policy, a choice shows only after its write, no second try is offered, and Back does not wait. The six tests fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.settings.*"
dod_exit: 0
dod_assert: DefaultsPageTest passes - the seven settings with their words, a choice that changes only its own setting, one write at a time, a failed write, a failed read, and Back. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - another order of the types or the methods (A1); swapped photo policies, layouts or switches (A1); a choice that changes a second setting (A2); a wrong control or group (A1); a format that stores PDF (A1); a stored choice is written again (A3); a choice shows after its write (A3); no second try after a failed read (A5) or a failed write (A4); a second try is offered during work (A5); the second try reads nothing (A5) or writes nothing (A4); Back does not wait (A6); Back never closes (A6); an old failure stays (A4); a failed choice counts as stored (A4); the store keeps a failed choice (A4); the control keeps a failed choice (A4); a failed write closes the page (A6); each write closes it (A6); a second Back after a failure does nothing (A6); Back waits for a read (A5); the write starts one step late (A3) (A6); two writes at once (A3)
doc_sync: None after merge.
---

# T2-CAP2-UI-DEFAULTS-RULES

## Deliverable
The rules of the page `Defaults`, without a screen (issue #706, screen fix 7).
New: `DefaultsPage.kt` and `DefaultsPageTest`.

## Why
Each new inspection starts on `Every item` for `Photo for`. A user who wants `Issues only` changes it at each setup, because no code writes the stored defaults.
`context/DESIGN.md`, "Defaults registry", holds the settings, their words and the rules for a failed read, a failed write and Back.

## Decisions
- **A choice is a change of the settings and no stored copy.** So a row that the page drew before a failed write cannot bring old values back.
- **The page gives the old value back to the store after a failed write.** Android changes the values in memory before it writes the file, and keeps them when the write fails (`SharedPreferencesImpl.commit`). Without the step, the setup page would start on a choice that the page `Defaults` no longer shows, until the next start of the app.
- **After a failed write, a second Back leaves.** The stored value is unchanged, and the control shows it. `context/DESIGN.md` names only the Back that came during the write.
- **A write counts from the tap.** The pages run on `Dispatchers.Main`, which runs new work only after the current event. So the page starts the work itself, and a Back in the same frame waits for the write.
- **The words of a switch choice are `on` and `off`** from the registry. The page shows a switch and no text for them.

## Not proven
- A failed write on a device. The test uses a store that keeps the failed value, as Android does.
- No device run, because no page uses this file.

## Order
- It only adds files and needs no open card, so it runs beside every other card.
- The page card needs it, and adds `DefaultsPage.kt` to the Coverage of the verify-main-screen skill.
- The page card also decides about a setting that no page reads yet. It must not promise an effect that the app does not have. `PhotoRound` and `startCompare` are merged and take `Rate OK on photo`, `Start with compare` and `Layout`, but no page calls them.

## Size estimate
The prototype adds 118 lines: `DefaultsPage.kt` 58, `DefaultsPageTest.kt` 60, on 020d426cb by `git diff --numstat`. The owner limit of 2026-12-22 is 120 lines, the card file not counted.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports. The split is then `DEFAULTS_ROWS` with A1 and A2 first, and the class with A3 to A6 after it.

## Drafting evidence
Runs of 2027-01-02 on 020d426cb, in a worktree with only this prototype.
- RED: exit 1. The six tests of DefaultsPageTest failed on their assertions. The other tests of the package passed.
- GREEN: exit 0 for the tests of the `dod_command` with `:app:lintDebug`. The six tests pass.
- Mutants: each of the twenty-nine behind the hygiene line fails a test. The unchanged copy passes.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.
