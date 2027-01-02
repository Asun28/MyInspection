# 自净化经验系统（Self-Improving Lessons）

> 目标：让工作流**吸取经验、自我进步**——遇到**同样的问题**时能自主解决，不再痛苦地重新推导。
> 本文件是流程说明；总经验真相源是热账本 `docs/lessons/LEDGER.md` 与冷库 `specs/archive/lessons-archive.md` 的并集；操作器是 `scripts/lessons.ps1`（其变更由 `DocSyncMap` 强制同步本说明）；触发器是 `lessons` skill。

## 三层经验（必须/按需/总）

| 层 | 名称 | 物理位置 | 加载方式 | 容量 |
|---|---|---|---|---|
| **Tier 1** | 必须加载的经验（铁律） | `CLAUDE.md` 「## 经验铁律」 | **每轮自动**入上下文 | **封顶 N 个驻留经验 id**（见 _config.ps1 `LessonsMustCap`，默认 10） |
| **Tier 2** | 按需加载的经验（主题） | `docs/lessons/<topic>.md` | `lessons` skill 按上下文触发 | 不限 |
| **Tier 3** | 项目总经验（热账本 + 冷库） | `docs/lessons/LEDGER.md` + `specs/archive/lessons-archive.md` | `lessons.ps1 search` 统一检索 | append-only |

必须层为何封顶：`CLAUDE.md` 每轮全量进上下文，是稀缺预算；铁律只能放**会复发且会卡死**的极少数。超限即淘汰最不活跃项回按需层。
**计量单位是驻留的经验 id、不是本节的条目数**：一条写着 `[L21][L205]` 的 Markdown bullet 包含 2 个驻留 id、占 2 个封顶单位，
封顶要管的正是后者——否则把几条并进一条 bullet 就能一边「合规」一边让每轮成本继续涨。判定核只有
`scripts/_lessons.ps1` 一处（`lessons.ps1 check` 与心跳探针 `lessons-cap` 共用）；小节标题找不到时两者一律
fail-closed 报错，不把「测不出」读成「未超」。

## 自净化闭环（capture → promote → purify → recall）

四步：**capture**（从会话级原始记录 progress.md「Errors」/ claude-mem / findings.md 精选入账 LEDGER.md Tier3）→
**promote**（达客观门槛晋升 Tier2/Tier1）→ **purify**（去重/合并/淘汰/封顶）→ **recall**（遇到问题先 search，命中即照 rule 做）。
**单向**：会话级 → 总账 → 按需/必须。绝不回灌（避免循环与第 4 个竞争记忆库）。

### 1. CAPTURE（捕获，低摩擦）
- 时机：排除一个非平凡错误后 / `task.ps1 -Phase cleanup` 复盘 / 用户说「记下来、复盘」。
- 命令：`pwsh -File scripts\lessons.ps1 add -Tags '..' -Severity blocking|major|minor -Symptom '..' -RootCause '..' -Rule '..' -Refs '..' [-Cost '浪费40分钟']`
- `add` 自动取当日日期、分配新 `id`、拒绝疑似 token/密钥。
- `-Cost`（可选）：本坑的**犯错成本 / 浪费时间**（如 `'浪费40分钟'`/`'半天返工'`），写进 meta 行末尾，提 Gotcha 信噪比；缺省则不写、不影响任何校验（向后兼容）。`list`/`search` 有则显示。

### 2. PROMOTE（晋升，客观门槛）
- **复发一次就计数**：老坑又踩到时用 `pwsh -File scripts\lessons.ps1 bump <id>`，别新增一条近义经验。
  `recurrence` 是**仓库级元数据**，与任何卡片无关，故 `bump` 一律写**主检出**的账本（经
  normalized common-dir + `git worktree list --porcelain` 解析；submodule 再按 repository-local `core.worktree`
  相对 common-dir 取 checkout，并以 show-toplevel/common-dir 反向验同仓）——在卡片 worktree 或 submodule 里跑也一样，写不进卡片 diff，
  于是不会再被范围闸/R3 #7 当作夹带改动拦掉而丢失。解析得到主检出却没有账本时 fail-closed
  报 `[LSN-PLANE-UNRESOLVED]`，**不**回落到当前检出。`add` 不走这条平面（新经验随卡入库是有意的）。
- `severity=blocking` **或** `recurrence≥2` → 够格进**必须层**（写一行进 CLAUDE.md 经验铁律 + 改 tier=must）。
- 否则进**按需层**（写入 `docs/lessons/<topic>.md` + 改 tier=ondemand）。
- 评估：`pwsh -File scripts\lessons.ps1 promote <id>`。

### 3. PURIFY（提纯，保持精悍）
- `pwsh -File scripts\lessons.ps1 check`：校验 id 唯一、字段完整、`enforced_by` 形态可认（占位符如 `TODO`/`N/A` 一律拒收）、
  必须层**驻留经验 id 数** ≤上限 且与 CLAUDE.md 同步。
- 超限：把 recurrence 最低 / 最久未触发的铁律降回按需层。
- 定期：合并近义条目、淘汰已过时（如某限制随升级 Pro 消失）的经验。
- **归档（热 → 冷）的选择规则 —— 本节是这条规则的权威表述**（`scripts/lessons.ps1` 与 `specs/archive/README.md`
  只指向这里，不各自复述）：`pwsh -File scripts\lessons.ps1 archive -DryRun` 预览候选，只选 **`tier=ledger` 且
  `recurrence=1` 且非当前最大 ID 且未被 `CLAUDE.md`/`CLAUDE.template.md` 引用** 的条目；确认后去掉 `-DryRun`，
  仍由既有 `archive.ps1 -LessonIds` 搬入冷库——**没有第二套搬运器**。它是机械预筛，不替代人工复核、不定时运行。
  - **预览与实跑同口径**：`-DryRun` 透传给同一个搬运器，故搬运器自己的拒绝在预览里就会出现、退出码一致，
    不会「预览报绿、实跑搬到一半才失败」。经**本入口**实际可达的拒绝只有两类：**非规范别名 id**（带前导零的
    写法；具体例子写在 `specs/archive/README.md`——本文件受闸 16 悬空引用检查，不能内联那种形态的 id）与
    **两侧并存但内容不一致**；另两类（拒最高 ID / 未知 id）在这里结构上不可达——最高 ID 已被选择器先行排除，
    候选又恒取自热账本、搬运器必查得到。
  - **元数据读不出来的条目一律留热**并报 `[LSN-META-INVALID]`，此时预览与实跑**都非零退出**（与 `check` 同口径）。
    但实跑的非零退出**不代表零搬运**：合法候选照样已经搬进冷库，退出码报告的是「账本里还有读不出的条目」，
    别把 exit 1 读成回滚；修好坏条目后重跑幂等。
  - `check` 的正文不变量也适用于归档：缺 `rule`，或 `severity=blocking` 却缺 `enforced_by` 的条目报
    `[LSN-ENTRY-INVALID]`、留热并令命令非零；元数据合法不等于整个条目有效。
  - 源 `docs/lessons/LEDGER.md` 缺席或不可读时报 `[LSN-LEDGER-SOURCE-MISSING]` 并零写入；错误路径不能被解释成空账本。
  - **定义「谁被引用」的常驻 `CLAUDE.md` 缺席时拒绝归档**：`-RepoRoot` 指向一棵有 LEDGER 却没有 `CLAUDE.md`
    的树时，`archive` 以 `[LSN-RESIDENT-SOURCE-MISSING]` 非零退出且零搬运——「读不到受保护集合」不等于「没有
    条目被引用」，后者会让整批 `tier=ledger` 条目静默搬冷。（`CLAUDE.template.md` 只在元仓存在，**单独**缺席
    属正常形态、不触发。）`check` 不受此限（只诊断、不移动数据）。
  - **「被引用」按裸写形态判**：`见 L26 之理` 与 `[L26]` 同样算引用（判定式与 `selftest.ps1` 闸 16 同源）。
  - **范围简写只保护两端点**：`L229–L232` 只保护 L229 与 L232，中间的 L230、L231 仍会进候选集——要保住某条
    经验就把 id 逐个写出来。

### 4. RECALL（检索，遇到问题先查）
- `pwsh -File scripts\lessons.ps1 search <关键词>` 查热账本 + 冷库 + 按需层；冷命中带 `[archived]`，命中即照 `rule` 做。
- 必须层每轮已在上下文，无需检索。
- `lessons` skill 在「复发/经验/复盘/踩过的坑」等语境自动触发。
- 冷库是只读历史面：对冷项执行 `bump/promote` 会 fail-closed，并给出
  `archive.ps1 -LessonsOnly -RestoreLessonIds <id>`。这是唯一受支持的反向例外：脚本先把完整块无损移回热账本、
  再从冷库移除；任一步失败都至少保留一份，冷热并存态可重跑自愈。不要手工复制或删除冷库正文。

## 从 scaffold 采纳的代码里的经验 id

`scripts/`、`.claude/`、`.github/` 下有一批代码是从上游 scaffold（`Asun28/claude-devops-scaffold`）整段采纳的：
2026-09-11 的 PR #297（合并提交 `d991cc92`，取自上游提交 `96ebfcec`）带进 461 行含 `L<数字>` 的代码与注释。
这些 id 是**上游账本**的编号，不是本仓 `docs/lessons/LEDGER.md` 的编号。两本账各自分配编号，所以同一个 id
在本仓通常是另一条经验：`scripts/selftest.ps1` 闸 17ib 引用的 L353，在上游是「信任一条绿色断言前，先查被断言的值
还能从哪些别的路径到达观测点」，在本仓是 check-secrets 的命名规则。核过的 9 个 id（L302、L303、L308、L313、L317、
L325、L337、L352、L353）都是这种情况。

看到这类引用，先查这一行来自哪个提交；来自 `d991cc92` 的，到上游账本查原意：

```powershell
git blame -L <行号>,<行号> -- <文件>
git show 96ebfcec:docs/lessons/LEDGER.md | Select-String -Pattern '^## L353$' -Context 0,6
```

本机没有该上游提交时，看 https://github.com/Asun28/claude-devops-scaffold/blob/96ebfcec2a1ff89ac77e665123978d7ae138c857/docs/lessons/LEDGER.md 。
`lessons.ps1 search` 只查本仓的经验，查不到上游 id 的原意。采纳来的文件保持原样，以免之后同步 scaffold 时冲突；
本仓新写的代码与文档只引用本仓账本的 id。已向上游报告，见 `docs/SCAFFOLD-SYNC.md`「Upstream lesson ids」一段。

## 与既有记忆面的边界（不重复）
其余记忆面各管各的、不与本系统重叠：`claude-mem`（若装）走自动 episodic 观察 + `mem-search` 召回；
`progress.md`/`task_plan.md`/`findings.md` 是会话/任务级 working memory（hook 注入、gitignored，不入库）。
lessons 系统只装**精选、跨任务、入库的工程结论**（`docs/`，公开安全）。

## 接入 task-loop（每张卡的复盘点）
`task.ps1 -Phase cleanup` 的 R5 文档同步之后，增加一步「复盘」：本卡若踩过非平凡坑，`lessons.ps1 add` 入账；
blocking 的当场 `promote`。这样每跑完一张任务卡，经验系统就**自动长一点、提纯一点**。

> 模板自带一批**工具链通用**经验（PowerShell/gh/git/worktree/codex；见 LEDGER.md 与 powershell-and-gh.md）——
> 这些坑与项目领域无关，新项目直接受用。项目特定经验随开发逐步累积。
- 2026-10-15 T2-PHOTO-INVARIANT-CLEANUP: ALWAYS prewarm the four resolved Gradle graphs online before shipping a card whose license gate reads POMs that may be older than Gradle's 30-day cache cleanup (source: L329 recurrence 2, PR 462 ship attempt 1)
- 2026-11-17 T0-SCRIPTS-ORPHAN-FUNCS: ALWAYS run a card's DoD through Get-ScaffoldDodPayload (the ship's payload) before shipping; a native command whose non-zero exit is a pass case, such as git grep with no match, needs $PSNativeCommandUseErrorActionPreference off before it and an explicit exit check after it (source: L388, PR 486 ship attempt 1)
- 2026-11-17 T0-SCRIPTS-ORPHAN-CLEANUP: NOTE when aidlc card close --cleanup stops at git worktree remove with 'Filename too long' (Gradle build outputs past 260 characters), git has already unregistered the worktree; delete the folder with Remove-Item -LiteralPath '\\?\<path>' -Recurse -Force, run git worktree prune, then rerun --cleanup (source: T0-SCRIPTS-ORPHAN-CLEANUP close after PR 490)
- 2026-11-17 T1-PRIVACY-MANIFEST-MEDIA: ALWAYS state an acceptance item as a property a test can decide, such as "the compiled classes of the package reference no android.* type", not as source text such as "imports no android.* type"; three R3 rounds each found legal Kotlin that a source regex missed (source: L309 recurrence 19, PRs 489 and 493, card amendment PR 496)
- 2026-11-26 T0-MAIN-SCREEN-INSETS: ALWAYS run the DoD and read its exit code before aidlc card attempt --outcome success, in a separate step, never in the same command line that also records the receipt (source: T0-MAIN-SCREEN-INSETS, withdrawn candidate 4081a44d)
- 2026-12-08 T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG: NOTE on the github ship path aidlc runs dod_command through the platform shell (cmd.exe on Windows), while check-cards parses it as PowerShell; a DoD valid in both uses node -e with no dollar sign, backtick or double quote in the payload (source: T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG, PR 514)
- 2026-12-08 T1-APP-ASSEMBLY-ROOT: NOTE aidlc builds the run-card context pack only from a plan_ref under plansDir (plans/) or docs/plans; a card whose plan_ref names a spec stops at cards-projected with 'Context plan source must be Markdown in plansDir or docs/plans', so point plan_ref at a plan file (source: T1-APP-ASSEMBLY-ROOT, plan commit a3ac1905)
- 2026-12-08 T0-APP-TEST-SOURCE-INPUTS: ALWAYS print every line of a search that backs an inventory acceptance item; a head -60 cut hid SensitiveSurfacePolicyTest from the A3 search, and R3 found it (source: T0-APP-TEST-SOURCE-INPUTS R3 decision 1, PR 519)
- 2026-12-08 T1-APP-FINALIZE-USECASE: NOTE in SQLDelight 2.3.2 a rollback in a nested transaction marks the outer one failed (childrenSuccessful = false), so catching the RollbackException inside the outer block still rolls everything back; a mutant of that form is equivalent and cannot fail a test (source: T1-APP-FINALIZE-USECASE, PR 521)
- 2026-12-08 T1-APP-TEMPLATE-ASSETS: NOTE in a task class declared in build.gradle.kts, a fully qualified java.security or java.util name fails with Unresolved reference, because java resolves to the project java extension; import the class at the top of the script (source: T1-APP-TEMPLATE-ASSETS, PR 522)
- 2026-12-08 T1-APP-PACKAGED-ASSET-READ: NOTE from Git Bash, cmd //c with a single-quoted gradlew line passes the quoted -Pkotlin.compiler.execution.strategy=in-process argument as a task name (Task not found); put the DoD line in a .cmd file outside the worktree and run that file (source: T1-APP-PACKAGED-ASSET-READ, PR 523)
- 2026-12-09 T2-MEDIA-OWNED-DISCARD: NOTE in Kotlin, list += path on a val MutableList<Path> fails to compile with 'val cannot be reassigned', because java.nio.file.Path is Iterable<Path> and the operator is ambiguous; call list.add(path) (source: T2-MEDIA-OWNED-DISCARD, PR 528)
- 2026-12-09 T2-MEDIA-PUBLISH-PROOF: NOTE the PreToolUse hook blocks git checkout -- <file>, so a guard mutant cannot be undone that way; reverse it with the inverse sed edit and compare the SHA-256 of the file with the committed one before the next mutant (source: T2-MEDIA-PUBLISH-PROOF, PR 530)
- 2026-12-09 T2-MEDIA-REUSE-PROBE: NOTE from Git Bash, a single-quoted JSON --argv for aidlc review repro reaches node with each double backslash collapsed to one, so a Windows path such as android\gradlew.bat fails JSON.parse; write the backslash as \u005c (source: T2-MEDIA-REUSE-PROBE, PR 531 repro of R3 F1)
- 2026-12-09 T2-MEDIA-HASH-IDENTITY: NOTE a Gradle DoD that runs :core:test before :app:testDebugUnitTest stops at the first failed task, so a mutant that breaks a core test hides the app tests; run each mutant with --continue to see every test it fails (source: T2-MEDIA-HASH-IDENTITY, PR 532)
- 2026-12-09 T1-APP-SAVE-ROOM-USECASE: NOTE in Kotlin, toList() of two or more items returns a java.util.ArrayList, so a public List property built with it can be cleared by a Java caller or a MutableList cast; wrap the copy in Collections.unmodifiableList (source: T1-APP-SAVE-ROOM-USECASE R3 decision 2, PR 534)
- 2026-12-09 T1-APP-COMMAND-SURFACE: NOTE in Java reflection, Constructor.getName returns the binary class name, which holds a $ for a nested class, so a filter that skips Kotlin internal members by a $ in the JVM name must not apply to constructors (source: T1-APP-COMMAND-SURFACE, PR 535)
- 2026-12-09 T1-APP-COMMAND-SHARED-TX: ALWAYS assert that a recorded transaction number is above the no-transaction value before you compare the reads with the write; an equality check alone passes a trace where every statement ran outside a transaction (source: T1-APP-COMMAND-SHARED-TX R3 decision 1, PR 536)
- 2026-12-09 T1-APP-COMPOSITION-ANDROID: NOTE kotlin.test on TestNG runs every test method of a class on one instance, so a mutable list held in a property collects entries from earlier tests; build recording state inside each test (source: T1-APP-COMPOSITION-ANDROID, PR 537)
- 2026-12-09 T1-APP-ASSET-DEVICE-PROBE: ALWAYS run a device card's builds, adb calls and DoD through one runner that starts each process with Start-Process and polls its descendants, from the first run; R3 rejected java-only polling and Gradle daemon logs three times because cmd.exe parents, launchers and helpers had no pid and exit check (source: T1-APP-ASSET-DEVICE-PROBE R3 decisions 1-3, PR 538)
- 2026-12-09 T0-APP-TEST-INPUT-GATE: NOTE in JDK 17, -XX:StartFlightRecording with a filename and no maxsize keeps a 250 MiB rolling recording and drops the oldest chunks, so a gate that reads the recording after the run must set maxsize=0; read it event by event, because RecordingFile.readAllEvents of 12 million events did not finish in the 2 GB Gradle heap (source: T0-APP-TEST-INPUT-GATE R3 decision 1, PR 539)
- 2026-12-09 T0-MAIN-SCREEN-SEEN-API33: ALWAYS stop a manual phone run at the first Not Met row and ask the owner before a rerun, even when the cause looks like a runner fault; on API 33, dumpsys window prints a visibleFrame= field in the ITYPE_IME InsetsSource line, so a parser must allow it (source: T0-MAIN-SCREEN-SEEN-API33 R3 decision 1 F1, PR 540)
- 2026-12-10 T0-CLAUDE-MD-AIDLC-WORKFLOW: ALWAYS run scripts/check-cards.ps1 on a new card before you register it; aidlc cards validate passed the acceptance label A1b that check-cards rejects, and the .md-only push to master skipped CI, so master failed card validation for every PR (source: T0-CLAUDE-MD-AIDLC-WORKFLOW, PR 543)
- 2026-12-11 T0-STALE-WORKTREE-CLEANUP: ALWAYS write a rehearsal on throwaway worktrees into the steps of a card and scope its forbid lines to this repository before the run starts; R3 blocked a cleanup run because its rehearsal removed three scratch worktrees and the forbid line named any worktree outside the baseline (source: T0-STALE-WORKTREE-CLEANUP R3 decision 1 F1, PR 546)
- 2026-12-11 T3-IMPORT-COMMIT-STAGING: ALWAYS force the marker directory and its parents up to a named durable root after an atomic rename; R3 blocked twice because a forced temporary file and ATOMIC_MOVE alone do not make the rename survive a crash (source: T3-IMPORT-COMMIT-STAGING R3 decisions 1-2, PR 548)
- 2026-12-11 T3-IMPORT-COMMIT-RECOVERY: ALWAYS delete a directory under a marker directory by its canonical path, after a check that the marker directory entry itself is a plain directory, as NoFollowLeafDeletion does; R3 blocked twice on a deletion through an alias of the marker directory and then through an alias above it (source: T3-IMPORT-COMMIT-RECOVERY R3 decisions 1-2, PR 552)
- 2026-12-12 T3-IMPORT-COMMIT-COMMITTER: ALWAYS detect an enclosing SQLDelight transaction with a closed probe transaction whose afterCommit flag stays false when nested; noEnclosing in 2.3.2 leaves the nested transaction installed when it throws (source: T3-IMPORT-COMMIT-COMMITTER R3 decision 3, PR 557)
- 2026-12-12 T2-CAP2-PHOTO-POLICY: ALWAYS record a behavioural RED, a failing assertion of the new test against the old logic with only the new API stubbed, even when the card's RED item asks only for a no-tests-found run; R3 blocked a discovery-only RED as non-behavioural (source: T2-CAP2-PHOTO-POLICY R3 decision 1 F1, PR 559)
- 2026-12-12 T2-LOOK2-THEME-WRAPPER: ALWAYS record a behavioural RED as well when the RED of a new test class is a missing result file: run the test against stubs that return the wrong object and record the failing assertion and exit code; R3 blocked a RED that ran no assertion (source: T2-LOOK2-THEME-WRAPPER R3 decision 1 F1, PR 561)
- 2026-12-14 T0-DECOMPOSE-SKIPPED-AUDITS: ALWAYS rerun the full selftest after an R3 repair that changes any file other than the card file, before the next R3; R3 blocked a candidate whose A9 run predated a selftest.ps1 repair (source: T0-DECOMPOSE-SKIPPED-AUDITS R3 decision 2, PR 585)
- 2026-12-15 T2-CAP2-DRAFT-DISCARD: ALWAYS time an in-memory window, such as an Undo window, on an injected monotonic clock apart from the wall clock that stamps rows, and give each window its own identity token; R3 blocked a 5 s window timed on currentTimeMillis whose tokens were equal by value (source: T2-CAP2-DRAFT-DISCARD R3 decision 1 F2 F3, PR 592)
- 2026-12-21 T0-UI-VERIFY-DRIVER: ALWAYS run the changed behaviour itself for the behavioural RED of a card whose DoD reads only script text, such as a device run of the new rule against the old logic; R3 blocked a missing-file RED, a source-text RED and a parameter-metadata RED in turn (source: T0-UI-VERIFY-DRIVER R3 decisions 1-3, PR 675)
- 2026-12-21 T0-UI-VERIFY-ORDER-COUNT: ALWAYS write a check text that a script puts into an XPath query as an XPath literal (single quotes, else double quotes, else concat); R3 blocked FindAll on once:Owner's, and Find in scripts/ui-verify-android.ps1 still interpolates the text raw (source: T0-UI-VERIFY-ORDER-COUNT R3 decision 1, PR 677)
- 2026-12-21 T1-CONTRAST-METADATA: ALWAYS make a checker that reads a YAML subset accept only an explicit list of line forms and fail closed on every other line, including blank-line continuations and empty quoted scalars; R3 blocked unsupported-yaml-resolves in all four decisions as each repair excluded one more form (source: T1-CONTRAST-METADATA R3 decisions 1-4, PR 681, follow-up #680)
- 2026-12-22 T0-SELFTEST-GIT-DEADLINE: ALWAYS build a hash in a card's dod_command with [char]35, never a space and #: aidlc reads dod_command raw, cuts it at a space and # as a YAML comment and keeps YAML quotes literally (source: T0-SELFTEST-GIT-DEADLINE attempt 1 and card revisions 1-2, PR 702)
- 2026-12-23 T2-NOTICE-CORRECTION-SCHEMA: ALWAYS make the behavioural RED of a schema card reach an assertion of the new queries: in a throwaway clone stub the generated API and remove the version and missing-table checks that stop the test earlier; R3 blocked a RED whose tests stopped at those checks (source: T2-NOTICE-CORRECTION-SCHEMA R3 decision 1, PR 756)
- 2026-12-23 T2-NOTICE-CORRECTION-CORE: ALWAYS compare a repeated input with the stored current value before a check against the clock, and test it with the clock moved back; R3 blocked a repeated delivery that a phone clock behind the stored time turned from AlreadyRecorded into a FUTURE rejection (source: T2-NOTICE-CORRECTION-CORE R3 decision 1, PR 766)
- 2026-12-23 T2-CAP2-UI-PROPERTY-SAVE: NOTE on a machine at full CPU load the main screen flow of scripts/ui-verify-android.ps1 took 171 to 181 s, so the 180 s limit of screenrecord left the video row Unverified in 3 runs; with the qemu, adb and driver processes of the own run at Windows priority AboveNormal it took 98 s and passed (source: T2-CAP2-UI-PROPERTY-SAVE device runs 4, 6, 7 and 8, PR 770)
- 2026-12-24 T5-BACKUP-ONE-RUN: ALWAYS hold one lock over the admission of a single run, the refusal of a second one and the release, when the refusal closes or overwrites what the caller passed; R3 blocked a compareAndSet with a separate read and close after it, because the run could end between them and a new run could take the same object (source: T5-BACKUP-ONE-RUN R3 decision 1 F1, PR 841)
- 2026-12-24 T5-RESTORE-SWAP-BACK: ALWAYS find the direction of the last rename when a start goes on after a process that ended between a rename and its directory sync, and sync the folder that got the file before the folder that it left; R3 blocked a recovery that synced all folders in one fixed order, because a power cut between two syncs could remove both names of the file (source: T5-RESTORE-SWAP-BACK R3 decision 1 F1, PR 852)
- 2026-12-29 T5-RESTORE-CANCEL-READ: ALWAYS look at the cancel again after a wait with a limit gives its result, before that result or its failure counts, and test it with the cancel and the end of the call directly after a look; R3 blocked a wait in steps of 100 ms that looked only before each step, so an answer given after the cancel still reached the caller (source: T5-RESTORE-CANCEL-READ R3 decision 1 F1, PR 968)
- 2027-01-01 T5-BACKUP-PAGE: ALWAYS let a device script read that no process of the app is left before it replaces or deletes files of the app, and keep its copy when that answer does not come; R3 blocked a cleanup that swallowed two failed force-stop calls and then put the files back, because the running app could overwrite them (source: T5-BACKUP-PAGE R3 decision 1 F1, PR 1002)
- 2027-01-01 T3-REPORT-SHEET-SHARE: ALWAYS test the return from the share sheet of Android after Home with a new process and with a new activity in the same process; Home finishes that sheet and gives its result to the old process or activity, so the new one showed no ready report, and after the first repair the title took the focus from the used action (source: T3-REPORT-SHEET-SHARE R3 decision 1, PR 1003)
- 2027-01-01 T5-BACKUP-ENTRY-FORM: ALWAYS hide a shown password also when the window loses the focus, not only at the pause of the activity, and prove hidden or shown with a picture from the emulator and not with the UI dump; the overview of the apps showed the live page of a resumed activity with the entry readable, and Compose gives the plain text of a hidden password field to the dump (source: T5-BACKUP-ENTRY-FORM device rows recents and form-hidden, PR 1005)
- 2027-01-01 T5-BACKUP-ACTION: ALWAYS go to a named folder in the document picker of Android before a device script saves, and look for the new file there; the picker opens in the folder of the last save, so a flow that read only Download did not find its own verified backup and left that file in a folder of an earlier card (source: T5-BACKUP-ACTION device run flow-1a, PR 1009)
- 2027-01-01 T5-RESTORE-END: ALWAYS look at the recording of a main screen part that stops at its first tap: a file of about 11 KB with only black frames means that the emulator booted without a picture, while the dump still lists the page, so the part is no pass and runs again after a cold boot, from part 3 on when part 4 to 8 stopped (source: T5-RESTORE-END device run part4-1a, PR 1010)
- 2027-01-01 T5-RESTORE-PAGE-CHOOSE: ALWAYS call removeState twice on a SaveableStateHolder entry whose page still shows when it is dropped, and prove it on a device with a stop of the activity before the close: in Compose 1.11.4 a stop writes the state of the showing page into the saved states, and one removeState drops only its registry, so a closed page opened again with its old state (source: T5-RESTORE-PAGE-CHOOSE device run restore-1a, PR 1012)
- 2027-01-01 T2-CAP2-DB-BEGIN-GUARD: ALWAYS read a forbid of reflection as valid for test doubles too, also through an older helper that uses Proxy; let the double delegate to an absent object (null cast to the type) and override only the expected calls, so that each other call fails (source: T2-CAP2-DB-BEGIN-GUARD R3 decisions 1 and 2, PR 1015)
- 2027-01-02 T2-CAP2-DB-LOST-WRITES: ALWAYS read the timestamp attribute inside the test report, not the time of the file, before you call a Gradle run fresh, and repeat it with --rerun after the test task when that time is before the start: the build cache of another worktree gives back an old report as a new file, so a DoD passed without a test run (source: T2-CAP2-DB-LOST-WRITES DoD on the merge commit, PR 1017)
- 2027-01-02 T5-RESTORE-PAGE-CONFIRM: ALWAYS run adb shell sync after a device script puts files of the app back and before the emulator is switched off, and compare the sha256 of the files after the next boot: 8 s after a copy without sync the switch-off left 131 of 137 files with 0 bytes and their old write times, which looked like a data loss by the restore (source: T5-RESTORE-PAGE-CONFIRM device run restore-3a and two trials, PR 1019)
- 2027-01-02 T5-BACKUP-RESTORE-FLOW: ALWAYS give the copy that a device script keeps of the app files its final name only after a comparison with the source and with a mark in it, copy back only from a marked copy, and delete on the device only a file whose full name the script chose; R3 blocked twice a cleanup that trusted a file or a copy nobody had proved: a foreign new file in Download, a half copy after a kill, and a copy of an older flow with fewer folders (source: T5-BACKUP-RESTORE-FLOW R3 decisions 1 and 2, PR 1024)
- 2027-01-02 T0-TEST-RESULTS-NOT-CACHED: NEVER make a number of the CI run of a PR a condition of the review in an acceptance item: the PR opens only after the review passes, so R3 blocks a number that cannot exist yet; let the item check it at the close, before the status is written (source: T0-TEST-RESULTS-NOT-CACHED R3 decision 1, PR 1025)
- 2027-01-02 T5-RESTORE-FLOW: ALWAYS compare database rows in a device script as whole rows with their table and with quote() and hex() of each column, and try two swapped lines of a note, NULL against empty text and a number against the same text on a real database; R3 blocked a flow that sorted the printed lines of all tables, so a restore that changed a record would have passed and the script would have deleted its own evidence (source: T5-RESTORE-FLOW R3 decision 1, PR 1026)
