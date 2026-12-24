---
id: T5-ERASURE-DOCS
title: Four documents say that Android deletes the data of the app in one call, and what the marker does
status: todo
depends_on: [T5-ERASURE-RESUME]
parallelizable_with: []
allow_paths:
  - context/DESIGN.md
  - docs/SECURITY.md
  - docs/inspection-app-requirements.md
  - docs/DATABASE-DESIGN.md
  - specs/tasks/T5-ERASURE-DOCS.md
plan_ref: plans/local-data-erasure.md
sweep: "On d12236e3, git grep -n -i for erasure, ERASE, 清除 and 擦除 in context and docs. The seven lines of section Text become wrong with T5-ERASURE-RUN and T5-ERASURE-RESUME. docs/UI-UX-ELEMENTS.md, docs/TASK-BOARD.md and the event registry of docs/DATABASE-DESIGN.md stay true."
requirements:
  - R1. Each of the four documents shall hold its lines of section Text in place of the lines that they replace.
  - R2. No other line of the four documents shall change.
forbid:
  - A change to a file of the app or to a file outside allow_paths
non_goals:
  - "The event registry of docs/DATABASE-DESIGN.md. Its categories stay reserved, and nothing writes them yet"
  - "The clipboard, the photos of older backups and the page itself: T5-LOCAL-DATA-ERASURE and the plan"
acceptance:
  - "A1 [R1] The DoD finds each of the seven lines of section Text once in its document, by SHA-256 (dod)."
  - "A2 [R1] Each sentence about the marker, the call and the order is true for EraseAllData.kt and AppComposition.kt on the execution base (reviewer-verified)."
  - "A3 [R2] The diff changes seven lines of the four documents (reviewer-verified against the diff)."
  - "A4 RED first - on base the DoD exits 1 with seven [DOD-FAIL] lines; Attempt evidence holds the exit code and the lines."
dod_command: node -e "const fs=require('fs'),cr=require('crypto'),nl=String.fromCharCode(10),want={'context/DESIGN.md':['3c52c8396faa5d5e','8f1e8530f889306c'],'docs/SECURITY.md':['0a0f138c68f079eb'],'docs/inspection-app-requirements.md':['e0af443bdf9d9bd7'],'docs/DATABASE-DESIGN.md':['ea09d478c06a2674','d2cb3180b4b992a9','b955bf0e7d8edc2d']};let bad=0;for(const f in want){const seen=fs.readFileSync(f,'utf8').split(String.fromCharCode(13)).join('').split(nl).map(l=>cr.createHash('sha256').update(l).digest('hex').slice(0,16));for(const h of want[f])if(seen.filter(x=>x===h).length!==1){bad++;console.log('[DOD-FAIL] '+f+' does not hold the registered line '+h)}}if(bad)process.exit(1);console.log('[DOD-PASS] all registered lines found')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds the seven registered lines, each once. On base it exits 1 with seven failures.
review_gate: codex {verdict:pass}
budget: 14
tdd: true
hygiene: Guard check in a scratch copy outside the repository, each must make the DoD exit 1 - one word of a line changed, in each of the four documents, and one line doubled. An unchanged copy exits 0.
doc_sync: None after merge.
---

# T5-ERASURE-DOCS

## Deliverable
Seven lines in four documents. They describe the erasure as T5-ERASURE-RUN and T5-ERASURE-RESUME built it. Lines 1, 3 and 4 name the two folders where a saved backup does not stay.

## Why
The documents describe an app that deletes each category itself, checks it, and deletes the diagnostics database last. With way 1, Android ends the app and deletes everything. So the app has no order of its own and no check of each file.

## Text
Each line replaces the line of the base that starts with the same words, except line 6. It replaces the line that starts with "Full local erasure has special ordering".

1. `context/DESIGN.md`:

   ```text
   `Delete all local data` is visually separated at the end of Settings under `Danger zone`. It first shows the exact app-owned categories that will be removed, the last verified backup fact, and `Encrypted backups you saved outside MyInspection will not be deleted.` The recommended secondary action is `Back up current data`; the destructive action remains disabled until the user types `ERASE`. Before execution, Back/Cancel returns focus to the Settings row. The page also names what stays: copies of files saved or sent outside the app, and a copied notice on the clipboard. It names `Android/media/nz.myinspection.app` and `Android/data/nz.myinspection.app`: a backup saved in one of these two folders is deleted too. It says that a backup holds neither settings nor report PDFs, that nobody can bring the records back without a backup, and that the app closes. During `ERASING`, Back, gesture dismissal, duplicate activation, and app navigation are blocked with one polite announcement. Android then ends the app and deletes its data, so the next start shows an empty app. A deletion that did not start says that nothing was deleted. A deletion that did not finish produces `Data removal incomplete` with one retry action at the next start and never renders old business content.
   ```

2. `context/DESIGN.md`:

   ```text
   | `confirmation-input` | instruction, exact token, input, match state | `RESTORE / ERASE / CLEAR`; empty/mismatch/matched; machine `EMPTY / MISMATCH / MATCHED / DISABLED` | Case-sensitive exact match enables the adjacent action; for contact clearing the word is `CLEAR`, for the deletion of all local data it is `ERASE`, and spaces around both are ignored; paste may be allowed but cannot bypass preflight | Error explains mismatch without repeating sensitive data | `OutlinedTextField` |
   ```

3. `docs/SECURITY.md`:

   ```text
   - 产品无账号，故“注销”等价为设备所有者显式执行 `Delete all local data`：影响预览后输入 `ERASE`，app 先写入不含数据的擦除标记，再调用 Android 的 `clearApplicationUserData()`。Android 结束进程，然后清除该 app 的全部内部存储与 app-specific external 存储、Keystore 条目、作业、闹钟、通知和 URI 授权。标记放在 device-protected storage，因为 Android 在其他内部存储之后才清空它；标记仍在时，下次启动在打开主库或诊断库之前重做清除。不写成功事件；Android 不报告单个未删除的文件，因此标记消失本身不证明全部清除。用户已复制到剪贴板的文本（含键盘的剪贴板历史）不在清除范围内，确认前明示。仅在诊断存储仍合法存在时记录取消/前置失败。用户经 SAF 保存到外部 provider 的加密 `.mibk` 不属于 app-owned 本机数据，绝不删除并在确认前明示；例外：`Android/media/nz.myinspection.app` 与 `Android/data/nz.myinspection.app` 是 app 自有目录，保存在其中的 `.mibk` 会一并清除，确认前同样明示。
   ```

4. `docs/inspection-app-requirements.md`:

   ```text
   - 本产品没有账号，故“账号物理注销”等价为 `Delete all local data`：二次输入确认后写入可恢复擦除标记，由 Android 结束 app 并清除其本机数据库、媒体、报告、设置、密钥、诊断、缓存与授权；成功不写日志，用户再次打开时 app 为空，取消/前置失败只在诊断存储仍存在时记录。用户自行保存的外部加密 `.mibk` 不删除且确认前明确说明；例外：保存在 `Android/media/nz.myinspection.app` 或 `Android/data/nz.myinspection.app` 内的 `.mibk` 会一并清除，确认前同样说明。
   ```

5. `docs/DATABASE-DESIGN.md`:

   ```text
   - Erasure deletes all four files. Android ends the process first, so no connection is open.
   ```

6. `docs/DATABASE-DESIGN.md`:

   ```text
   Full local erasure is one call of Android, `clearApplicationUserData()`. Cancellation, rejection and a marker that could not be written may append `LOCAL_DATA_ERASE`. Once the user confirms, the app writes a marker without data into device-protected storage, and no logger may write after it. Android ends the process and then deletes the main and the diagnostics database with all other data of the app; it empties device-protected storage after the storage that holds the databases. While the marker exists, the next launch repeats the call before the app opens the main or the diagnostics database. After a success no marker, event or database exists, and the next launch shows an empty app. Android reports no single failure, so an absent marker alone does not prove a success.
   ```

7. `docs/DATABASE-DESIGN.md`:

   ```text
   - Erasure tests prove that a launch with a marker repeats the call before the main database opens. The device check proves that success leaves no database and an empty app. The card that adds the diagnostics database proves that a cancellation or failure before the deletion may log, and that success leaves no diagnostic DB/event.
   ```

## Order
After T5-ERASURE-RESUME, and before T5-LOCAL-DATA-ERASURE.

## Drafting evidence
- RED: on the base the command exits 1 with seven [DOD-FAIL] lines.
- GREEN: the prototype exits 0 with [DOD-PASS].
- Guard check: each of the four changed words and the doubled line made the command exit 1.

## Size estimate
A prototype changes 14 lines by `git diff --numstat`, added/deleted: `context/DESIGN.md` 2/2, `docs/DATABASE-DESIGN.md` 3/3, `docs/SECURITY.md` 1/1, `docs/inspection-app-requirements.md` 1/1.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the command prints [DOD-PASS].
