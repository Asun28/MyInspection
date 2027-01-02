# CLAUDE.md


This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

> EN: This file is the resident agent contract that every Claude Code session loads. It indexes file placement, naming, hard boundaries, key invariants and the delivery workflow (the aidlc loop). Details live in `docs/` and `specs/`.

**MyInspection** · MyInspection。**本文件是索引**：架构/契约/任务卡/验收细节见 `docs/` 与 `specs/`。

> **Entry pointer**: new work starts with `aidlc goal new "<request>"`, which routes it by size and kind (section AI-native SDLC (aidlc) below).
> The trigger phrase `根据脚手架` still fires the `UserPromptSubmit` hook `route-new-work` (`.claude/hooks/route-new-work.ps1`). Its size question (`ProjectTier` in `scripts/_config.ps1`) and its funnel skills can help shape an idea.
> Its injected text sends every new card, Tier S and scaffold-core included, through the aidlc loop on the `shipPath` of `aidlc.config.json`.

## 文件放置约定（强制）
- **禁止在仓库根随意新建文件**；按用途归入对应目录（每个目录有 `README.md` 提示放什么）：
  `backend/`（后端 / API / 代理服务，Python 惯用 `backend/app/`）· `frontend/`（前端）· `prompts/`（应用调用 LLM 的提示词模板）·
  `context/`（给 AI 代理的持久领域上下文，入库共享）· `data/`（本地数据 / RAG 语料 / 向量索引，内容 gitignored）·
  `configs/`（应用 / 代理配置）· `tests/`（项目级集成 / 端到端测试）· `scripts/`（PowerShell 脚本）·
  `docs/`（**所有项目文档**，架构决策入 `docs/adr/`）· `specs/`（任务卡 / 契约）· `runtime/`（运行时产物，gitignored）。
  用不到的骨架目录可删（删后从 `scripts/selftest.ps1` 的 `$RootAllow` 移除对应项）。
- **任何新文档一律写进 `docs/`**（或 `specs/`），**不得**新建在根目录。新建后在「权威文档」索引登记。
- 根目录**只允许**这些顶层文件：`README.md` `AGENTS.md` `CLAUDE.md` `LICENSE` `pyproject.toml`
  `.gitignore` `.gitattributes` `uv.lock`（及上列目录与 `.github/` `.claude/`），以及 aidlc init（PR #464）铺入的 `aidlc.config.json` `aidlc.ops.example.json` `bands.yaml` `REVIEW.md` 与目录 `intent/` `plans/` `evals/`。其余文件都属违规。
  （`AGENTS.md` 是给 Codex/OpenAI 系工具的薄指针，只指向 `CLAUDE.md`；agent 指令的真相源仍是 `CLAUDE.md`，勿双写。）
- **三类「提示词 / 上下文」别混**：`prompts/`=应用运行时喂给 LLM 的模板（入库）；`context/`=给代理的领域知识（入库）；
  `CLAUDE.md`=给开发助手 Claude 的指令；`_local/models/`=私有模型系统提示 / 输出转储（不入库）。
- **内部/工作/设计文档一律放 `_local/`**（已 gitignore，永不入任何仓库）；临时验证文件放 `.secrets/`（gitignored，用完即删）。
  例外：`task_plan.md`/`findings.md`/`progress.md` 因 planning-with-files 钩子按 cwd 读取**必须**留在根目录，已 gitignore。
- **项目内复用资产沉淀归位（验证过就沉淀）**：验证过的资产按类型落到固定位置——**页面结构/组件规范/业务判断/路由约定** → `context/`（项目约定，入库共享）；**踩过的坑** → `lessons`（`scripts/lessons.ps1 add`）；**架构/选型决策** → `docs/adr/`；**元层（脚手架自身）的缺陷/改进** → **上游 issue**（`scripts/scaffold-sync.ps1 report`，账在 `docs/SCAFFOLD-SYNC.md`）。判据不靠感觉：修复该落在 `scripts/`/`.claude/`/`.github/` 就是上游的事，落在 `android/`/`configs/` 就是自己开卡。**红线**：别把业务具体实现（表单/列表/结果页模板等）塞进可复用元层（CLAUDE.md / 脚手架）——元层只装**工具无关的约定/标准/清单**，项目资产沉淀到 `context`/`lessons`/`adr`。

## 命名约定（强制 · 复用既有，禁止新造）
> **给 AI 编码 agent 的确定性契约**：新建任何带名字的工件前，先在下表找它属于哪一类，**套用既有正则/形态**——
> 不要即兴发明新的命名体系，也不要为放它而新建目录。落位看上面「文件放置约定」，写入范围看任务卡 `allow_paths`。

| 工件 | 命名形态 | 机检/来源 |
|---|---|---|
| 任务卡 id（= 文件名 = branch = worktree 末段） | `T<阶段号>-<大写短横名>`，正则 `^T\d+-[A-Z0-9]+(-[A-Z0-9]+)*$`（如 `T0-SCAFFOLD`/`T2-API`） | `scripts/check-cards.ps1` |
| 经验 id | `L<序号>`，全局唯一、永不复用 | `scripts/lessons.ps1` |
| 主题经验文件 | `docs/lessons/<topic>.md`，`<topic>` 用小写短横（kebab） | `docs/LESSONS.md` |
| 参考文档 | `docs/references/<name>-llms.txt` | `docs/references/README.md` |
| 架构决策 | `docs/adr/` 下按其 `README.md` 约定 | `docs/adr/README.md` |
| 模板占位符 | 双大括号包裹的 `UPPER_SNAKE`（见 `init-scaffold.ps1` 的 token 清单） | `init-scaffold.ps1` |
| 卡的 DoD 脚本 | `scripts/dod/<任务卡 id>.ps1`，一卡一个，由该卡 `dod_command` 以 `pwsh -NoProfile -File` 调用 | 该卡 `dod_command`；`scripts/selftest.ps1` 闸 1 与闸 7 |

- **复用 > 新造**：已有命名体系覆盖的场景，必须沿用；确需新增一类工件命名时，**先在本表登记一行 + 指明机检来源**，再使用。
- **禁止新建顶层目录**：根目录条目白名单由 `scripts/selftest.ps1` 的 `$RootAllow` 机检；要加目录先改白名单并在上表/放置约定登记。
- Branch and worktree names are never chosen by hand. Both come from the card id: branch `<ID>` and worktree `<worktreeRoot>\<ID>` (`worktreeRoot` in `aidlc.config.json`), as the aidlc PREPARE directive names them. A card's `branch` and `worktree` fields are display only, and `check-cards.ps1` rejects drift from the id.

### 代码与接口命名（下游业务码 · 每类只认一种，禁止混用）
> 给 AI 编码 agent 的确定性契约：每个类别**只有一个**规范选择、沿用生态惯例，**不在同一项目里换着用**（命名随机漂移正是要根除的）。
> 机检：Python 由 ruff `N`（pep8-naming，见 `pyproject.toml`）确定性拦截；前端由 eslint 拦；HTTP/MCP 无通用 linter，靠本表 + R3 评审守。

**Python（`backend/`）**：模块/文件/包/目录 `snake_case`（✓`user_service.py` ✗`UserService.py`）· 函数/方法/变量 `snake_case`（✓`get_user_by_id` ✗`getUserById`）· 类/Pydantic 模型/异常 `PascalCase`（✓`OrderRequest` ✗`order_request`）· 常量 `UPPER_SNAKE`（✓`MAX_RETRIES`）· 私有成员前导单下划线 `_name`。

**HTTP API（REST）**：路径段小写短横 + 集合用复数名词（✓`/api/v1/user-profiles` ✗`/api/v1/getUserProfiles`）· 版本前缀 `/v<N>/` · 路径/查询参数 `snake_case`（✓`/orders/{order_id}?page_size=20`）· JSON 字段 `snake_case`（与 Python 全栈一致，✗ 混用 `createdAt`/`created_at`）。

**MCP（server / tools）**：server 名 `kebab-case`（✓`doc-search`）· tool 名 `snake_case` 动宾（✓`search_documents`/`create_issue` ✗`DocSearch`）· tool 入参（JSON schema 字段）`snake_case`（✓`{"query":…,"max_results":…}`）· resource URI `scheme://path` 全小写（✓`doc://reports/q3`）。

**前端（`frontend/`，TS/JS）**：组件/类型/类 `PascalCase`（✓`UserCard`）· 变量/函数/hook `camelCase`（hook 以 `use` 开头，✓`useAuth`）· 组件文件 `PascalCase.tsx`，其余 `kebab-case.ts`（✓`UserCard.tsx`/`api-client.ts`）· 常量 `UPPER_SNAKE` · CSS 类 `kebab-case`（✓`.user-card`）。

**环境变量**：一律 `UPPER_SNAKE`（✓`DATABASE_URL`）。

**默认即契约**：上表是本脚手架默认选择；项目若需不同口径（如 JSON 用 camelCase），**只在本表改这一处** + 配置对应 linter，全项目统一——**禁止逐文件即兴切换**。新增一类接口命名时先在此登记一行。

> **分语言细则可拆进 `.claude/rules/` 懒加载（给本文件瘦身）**：改某一类文件时才需要的细则（编辑期注意项、目录指针），可拆成
> `.claude/rules/<name>.md` + `paths:` frontmatter（如 `paths: backend/**/*.py`），只在 Claude **Read 到**匹配文件时才注入——
> 主 `CLAUDE.md` 回归「索引 + 每轮必须的铁律」，不当文档库。**但坑**：`paths:` 只在 **Read** 触发、**Write/创建新文件时不触发**——
> 所以**创建期必守的契约（上面这张命名表、文件落位）留在主文件 + 靠 linter 兜底**（Python=ruff `N`、前端=eslint），别只放进懒加载 rule。
> rule 只放**指针**（不复制命名表正文，免双源漂移）；只用项目级 `.claude/rules/`，别用用户级 `~/.claude/rules/`（其 paths 有 bug）。详见 `.claude/rules/README.md`。

## 当前阶段

Per-card delivery history up to 2026-11-17 (merge commits, PRs, R3 rounds, lessons) is in `docs/DELIVERY-LOG.md`, newest first. Each card under `specs/tasks/` records its own status.

## 权威文档（按序读）
1. `docs/DEVOPS-WORKFLOW.md`: operating manual of the scaffold workflow (`task.ps1`, `review.ps1`, `post-merge.ps1`). New cards follow the aidlc loop (section Delivery workflow). The manual still documents the scripts that stay as tools.
2. `docs/LICENSE-POLICY.md` — 依赖许可硬规则
3. `docs/SECURITY.md` — 机密/边界/评审闸门的安全约定
4. `docs/LESSONS.md` — 自净化经验系统（三层 + 闭环；总账 `docs/lessons/LEDGER.md`，操作器 `scripts/lessons.ps1`，`lessons` skill）
5. `specs/` — 任务卡（计划的可执行投影；`specs/README.md` 有格式与依赖图，**及「建新项目时评估外部 spec 套件」referral**：本项目需求若需更重的独立 spec 纪律，先评估 spec-kit / OpenSpec、取契合做法作可选叠加层，保持计划=唯一真相源）
6. `docs/IDEA-TO-PLAN.md` — 想法→计划**前置漏斗**总览（3 步：1-brief 理需求 → 2-options 搜选型 → 3-plan 写计划；非技术也读得懂）+ **按规模档位表**（T0 极简/T1 标准/T2 完整，建议跳过哪些链；`_config.ps1` 的 `ProjectTier` 是软提示），配 `docs/SCOUT-OPTIONS.md`（第二步搜现成方案+评可行性+选 base，方法 harvest 自 Superpowers+gstack）；规划 harness（第三步引擎）细节见 `docs/PLAN-FORGE.md`（想法→审计→拆卡 多 Agent 流水线）
7. `docs/HANDOFF.md` — 会话交接标准（planning-with-files 三件套 + 零歧义 HANDOFF 块；和 AI agent 跨 session 接力的硬契约）
8. `docs/QUALITY-RUBRIC.md`: the R3 rubric of the scaffold workflow (`review.ps1`): block when unsure, and give evidence for every reason. The aidlc R3 reviews under `REVIEW.md`.
9. `docs/HARNESS-REVIEW.md` — 随模型变强**给脚手架做减法**的仪式（逐闸门 stress-test 其假设）
   - Companion reading: `docs/HARNESS-LIFECYCLE-AND-R3-DIAGNOSIS.md` walks through the scaffold workflow step by step (requirement, design and tech debt, card, R1-R5, PR and merge) and holds the R3 timing evidence of PR #20. It is a record, not a second source of truth. Where it conflicts, this index and the aidlc loop decide.
10. `docs/references/` — 喂给 agent 的依赖文档层：**静态** `*-llms.txt` +（当前默认）**动态** Context7 MCP（按**实际 pinned 版本**取实时 API 文档，治「模型幻觉过时/错版本 API」；根 `.mcp.json` 已声明）；「不在上下文里=对 agent 不存在」。索引/用法见 `docs/references/README.md`；自带 `uv-llms.txt`
11. `specs/tech-debt-tracker.md` — 技术债追踪（持续小额还债，非周期大修）
12. `docs/PROJECT-BRIEF-TEMPLATE.md` — 产品简报模板（规划上游：what/why；由 `shape-idea` skill 即漏斗第一步产出，照 `docs/PLAN-TEMPLATE.md` 手工扩写成 PLAN）
13. `docs/LOOP-ENGINEERING.md` — **三层回路**（①AI 编码/分钟 ②人定方向/小时 ③真实用户/天–周；及③的两条回流正门）+ 心跳（cadence 发现+分诊，`scripts/triage.ps1`）+ 理解债闸 + judgment 经验（loop-engineering / RSI 落地）
14. `docs/EVAL.md` — 能力完成度自评方法论（opt-in stub：确定性 exit-0/1 eval 标准；四维 frontend-behavior/backend-mcp/security/functional；LLM-judge 留上游不当闸；不带 runner/套件，下游自建自接 CI）
15. `docs/DELIVERY-OPS.md` — **合并之后**交付/运维方法论（opt-in 姊妹篇：集成/e2e 测试层 · 结构化日志/可观测 · 灰度+feature-flag · CD 部署/回滚/staging；全为方法论+标准+占位、工具无关；**脚手架永不自动发布**，CD 下游接线）
16. `docs/RELEASE-CHECKLIST.md` — **发布前收口清单**（工具无关、可勾选）：整合已有闸（防泄露 `check-secrets -Strict` / `verify`）+ 授权/认证安全自查（越权 IDOR/会话固定/token 存储/CSRF/密码哈希）+ 可观测 + 灰度/回滚。小项目按需取子集
17. `docs/FRONTEND-FLOW.md` — **前端生成闭环**（T2 档 · 复杂多页前端）：四段串现有件（生成前/中/后/资产回流）+ **流程卡(页面地图)** 与 **意图卡(单页目标)** 两个模板；流程卡→经 `plan-forge` 审计、`decompose-cards` 投影，意图卡→`grill-design` 拷问敲定；驱动卡 `.claude/skills/frontend-flow`。**不重造引擎**，简单单页前端直接 `frontend-design`+pencil
18. `docs/SCAFFOLD-SYNC.md` — **fleet 回路 + 决策账**：`check` 展示上游 Downstream 耦合组；`report` 反哺 issue；每版记 applied/partial/skipped。`ScaffoldOriginVersion` 是不可变来源（v0.29.0），`ScaffoldVersion` 是已裁决高水位（v0.47.0）；缺/坏账只回退 origin。`scaffold-stale` 只读本地 ref、绝不 fetch；本次耦合采用与未覆盖项见 `docs/SCAFFOLD-UPSTREAM-ADOPTION-20260910.md`
19. `docs/DATABASE-DESIGN.md` — 离线主证据库、诊断库、文件存储、写权限、生命周期、读模型与诊断导出的设计权威
20. `docs/adr/0006-offline-security-backup-hardening.md` — ADR-0002 的离线安全、密钥、provider 失败隔离与恢复验证加固；保留整包/按物业备份范围
21. `docs/UI-UX-ELEMENTS.md` — UI 页面、Overlay 与状态的 Elements 覆盖索引；规范细节唯一服从 `context/DESIGN.md`
22. `specs/android-module-boundaries.md` — 审校补全的产品模块所有权、窄接口与复用约束（后续卡实现，非已编译 API）；版本与卡依赖见 TASK-BOARD 的 2026-09-06 补卡计划

23. `docs/adr/0008-compliance-update-trust.md` — 规则离线签名与信任根、版本/日期/恢复矩阵及用户决策证据；导入实现按 A1–A8 后续交付

24. `docs/plans/PREREVIEW-REMOTE-ADOPTION.md` — prereview 最终契约、策略和 FACTS-LIB 的远端采纳边界与验证。
25. `docs/PREREVIEW-PROTOCOL.md` — PR review v2 阶段 1a **建议性发现包**的人读协议：规范顺序、进包内容与两个 worker 各自可见面、worker 命令契约、记录/覆盖形状（契约本体 = `specs/prereview-record.schema.json`）、发现分类 C1–C7、20 个 `[PRE-…]` 状态码表（与 schema 枚举双向锚定）、首次真跑清单、link-r3/recall 与 1a 检查点；1b 只留状态码行 + 指针段。codex R3 仍是唯一合并闸、包不进其提示词
26. `docs/DELIVERY-LOG.md`: per-card delivery history up to 2026-11-17 (merge commits, PRs, R3 rounds, lessons), newest first, moved verbatim out of this file.
27. `docs/TESTING-STRATEGY.md`: which check proves which change, how to sort a failed run, and when to repeat it. It is a copy of an aidlc template, so change the template first.

## Delivery workflow (each card)
Cards run through the aidlc loop: skill `.claude/skills/aidlc-loop/SKILL.md`, the commands of the section AI-native SDLC (aidlc) below, and the settings in `aidlc.config.json`.
- **Not run for new cards**: `scripts\task.ps1 -Phase start|ship|cleanup`, `scripts\review.ps1`, and `scripts\post-merge.ps1 r5` and `retire`. `docs/DEVOPS-WORKFLOW.md` and `docs/DELIVERY-LOG.md` keep the record of that scaffold workflow. The other scripts stay as tools, for example `scripts\verify.ps1` (the CI E2E verify gate), `scripts\check-cards.ps1` (a CI step), `scripts\selftest.ps1` and `scripts\post-merge.ps1 prune` (deletes merged card branches; see section 执行边界).
- **Tier S and scaffold-core cards** run through the aidlc loop like every new card and ship on the `github` path.
- **Plans**: a card's `plan_ref` names a Markdown file under `plans/` or `docs/plans/`, the only plan sources the aidlc context pack reads (owner ruling, AIDLC issue 947). A card whose design lives elsewhere, such as `specs/`, `docs/adr/`, `context/DESIGN.md` or `docs/TASK-BOARD.md`, gets a plan under `plans/` that points to that design. `plans/app-boundary-assembly.md` is the example. `aidlc cards validate` refuses any other `plan_ref` on a card that is not merged or superseded (`[CARD-PLAN-REF]`).
- **Registration**: register a new card without `## PR summary` and `## Attempt evidence`. Both describe a run that has not happened, and the card PR adds them. Before the registration commit, run `pwsh -NoProfile -File scripts/report-card-registration.ps1 -Staged`. CI runs the same report next to `scripts/check-cards.ps1`. It warns and exits 0.
- **Worktree**: code changes happen in the card worktree, never in the main checkout.
- **TDD**: write the failing test first, make it pass, then refactor; contract tests with mocks pass 100%. aidlc runs the card's `dod_command` through the platform shell (cmd.exe on Windows). `aidlc card attempt` records the RED and DoD receipts.
- **R3 review**: `aidlc review r3 <ID>` runs `formalReview` of `aidlc.config.json` under `REVIEW.md`: Codex `gpt-6-astra`, and `claude-opus-5-6` only while Codex is held on quota. The argv pins the model, so a user-level `~/.codex/config.toml` cannot change it. A missing or malformed verdict blocks the ship. `preReview.command` is empty, so no R2 pre-review runs. `ReviewModel` and `ReviewEffort` in `scripts/_config.ps1` pin only the reviewer of `scripts\review.ps1`; aidlc does not read them.
- **Ship**: on the `github` ship path aidlc pushes branch `<ID>` and opens the PR with the card's `## PR summary` as its text. It squash-merges the PR after the check `required` concludes success, every other reported check ends success, neutral or skipped, and the R3 verdict binds the candidate.
- **Closure**: `aidlc card close <ID>` records the closure steps, and the session commits the card's `status: merged` on master. `aidlc card close --lesson` appends at most one line to `docs/LESSONS.md`, only when a review block or an incident taught a rule the playbook did not state; otherwise `--skip-lesson` records why. PREPARE reads `docs/LESSONS.md` once per card. Past lines are never rewritten.
- **Old `doc_sync` steps**: closure does not update `docs/TASK-BOARD.md`. A `doc_sync` value that asks for the TASK-BOARD row, a CLAUDE.md current-stage line or `post-merge.ps1 r5` belongs to the scaffold workflow, and the session does not do it.
- **CI**: `ci.yml` runs on push and pull request for `[main, master]`; a push that changes only `.md` files or `docs/` skips it. `cards.yml` runs card validation alone: check-cards, then the card ratchet. It runs on each pull request and on a push that touches `specs/tasks/**` or `specs/archive/tasks/**` (owner ruling 2026-12-21, issue #603). The required check `required` aggregates the `verify` job. `scaffold-selftest.yml` runs on a default-branch push to its paths, daily and as a manual canary, never on a pull request. Its matrix sets the shards and timeouts of both OSes, and their union covers all 17 gates (checks 8.2d, 8.2e and 8.2h). A meta-layer change still needs a full local selftest before merge, besides the card DoD, verify and R3. Exempt (owner ruling 2026-12-23): a card whose only meta-layer changes are in a `.claude/skills/verify-*/SKILL.md` and in the flow script `scripts/ui-verify-main-screen.ps1`. It runs `scripts/selftest.ps1 -Only 1,7` and its emulator run instead. The driver `scripts/ui-verify-android.ps1` is not exempt.
  The push trigger detects after the fact; it does not block a push. Without an enforceable ruleset (free private repository), a failing direct push turns red. This matters most for the secret-leak gate: a leaked key must be found before it can be rotated.
  Only two layers enforce before a push: the local pre-push hook that `gh-bootstrap.ps1` installs (only in clones that have it) and a server-side ruleset (needs GitHub Pro or a public repository).
- **Test hygiene (R4)**: prune redundant tests by surviving mutants (each card's `hygiene` field).
- **Where this repository differs from the template**: the section AI-native SDLC (aidlc) is the generic aidlc text. Here a card's `dod_command` runs the checks that card names; it runs a typecheck only when the card names one. For a PR that `scripts/ci-docs-scope.ps1` classifies as docs-only, CI skips Pytest, the Gradle build, the license gate and E2E verify; the card checks and the secret-leak gate still run.
- **Older text**: a Tier-1 lesson (section 经验铁律) or another section that names `task.ps1`, `review.ps1`, ship rounds or a review outside the configured gates describes the scaffold workflow. For new cards, the aidlc loop and the hard limits of the section AI-native SDLC (aidlc) decide.
- 一次性建仓：`scripts\gh-bootstrap.ps1`（建仓 + main 规则集加固；**仅 `_config.ps1` 配置的个人账号**；推送前转调防泄露闸）
- 变 public 前防泄露：`pwsh scripts\check-secrets.ps1 -Strict` 须全绿——核心数据库/密钥/凭据须既被 gitignore、又**未被 git 追踪**（已追踪 → `git rm --cached`，gitignore 救不了已追踪文件）。模式集单一真相源，`gh-bootstrap` 复用之；见 `docs/SECURITY.md`

### Delivery layer (scripts, skills and hooks)
- **Scripts** are deterministic, and CI, people and Claude run the same scripts. **`.claude/skills/aidlc-loop`** drives a card ("do or ship <ID>"). **`.claude/skills/task-loop`** drives the scaffold workflow and is not used for new cards.
  **`.claude/hooks/guard-frozen.ps1`** (PreToolUse) refuses edits to frozen paths (`FrozenPaths` in `scripts/_config.ps1`).
  **Codex** is the R3 reviewer that `aidlc review r3` calls; `formalReview` also names its quota fallback.
- **`.claude/skills/shape-idea`**=想法→计划漏斗**第一步（1-brief）**：AI 自驱**发散→收敛**——发散(做加法：web 搜+社交/论坛 挖痛点/竞品/跨域/What-if → 机会地图)，收敛(做减法：KANO/MoSCoW 排序 → 砍伪需求 → MVP → 用户故事+验收标准) → 写 `_local/1-brief.md`。**适配 AI 不适配人**：AI 干活、人只在两个闸口定方向。说「我有个想法 / 帮我理需求 / brainstorm」即触发；批准后进第二步 `scout-options`。总览见 `docs/IDEA-TO-PLAN.md`。
- **`.claude/skills/grill-design`**=漏斗**第三步写 PLAN 前**的设计决策交互式拷问:沿设计决策树**一次一问、每问给推荐、消解依赖**,把技术设计(数据模型/契约/状态机/模块边界/错误路径)敲定再落 `PLAN-TEMPLATE` → `plan-forge`。介于 shape-idea(需求层)与 plan-forge(自动审计)之间,减少 `fix-first` 往返。说「grill / 拷问设计 / 写计划前敲定设计」即触发。
- **`.claude/skills/lessons`**=自净化经验系统（遇复发问题先查、解决后入账、自动提纯/封顶）；说「复盘/这个坑/经验」即触发。
  `lessons.ps1 bump` 的当前路由先规范 common-dir 与 `git worktree list --porcelain`：普通仓取首条真实 checkout；
  submodule 仅在首条等于 common-dir 时按 repository-local `core.worktree` 解析，并以候选 `show-toplevel` + common-dir
  反向验同仓。初始仓库探针失败才回落；仓已识别后的拓扑失败统一 `[LSN-PLANE-UNRESOLVED]` fail-closed。
  配套 **Stop hook `.claude/hooks/lessons-reminder.ps1`**（会话结束打印经验捕获模板）。
- **`.claude/skills/planning-with-files`**=文件化规划 + **不能模糊交接**（和 AI agent 跨 session 接力）。跨会话/交接/多 agent 接力**必用** cwd 三件套
  `task_plan.md`/`findings.md`/`progress.md` 跟踪（同 session 内按判断，>5 步仅启发非硬闸）；离场前写 `progress.md` 末尾 HANDOFF 块并 `pwsh scripts\handoff.ps1 check`（必 PASS）。
  **SessionStart hook `handoff-resume.ps1`** 到岗即打印续接指针、**Stop hook `handoff-reminder.ps1`** 离场前提醒校验。标准见 `docs/HANDOFF.md`。
- **`.claude/skills/triage`**=脚手架心跳（loop-engineering）：`scripts/triage.ps1 scan` 只读 cadence 扫描各子系统 → `_local/triage-inbox.md`，
  **只发现不行动**，act 走既有交付链；说「triage / 扫一遍待办 / 心跳」或 `/loop` 即触发。理解债自检
  （别盲信 loop 产出）标准/动机见 `docs/LOOP-ENGINEERING.md`。
- **`.claude/skills/frontend-flow`**=前端生成闭环**串联驱动卡**（T2 档 · 复杂多页前端才用）：把现有件串成「生成前→生成中→生成后→资产回流」四段——PRD 复用 `shape-idea`/`PROJECT-BRIEF`(+前端补充节)、生成规则复用 `frontend/README` 5 闸+design tokens 真相源；生成中产出**流程卡(页面地图)→经 `plan-forge` 审计、`decompose-cards` 投影任务卡**、**意图卡(单页)→`grill-design`** 拷问敲定；生成后路由 **pencil MCP**/Claude Design/v0(L26 不绑死单一)+`frontend-design`/`taste-skill` 局部改；验证过的区块回流 `context/frontend-assets/`。**不重造拷问/审计/编辑器引擎**（边界见 `docs/FRONTEND-FLOW.md`）；T0/T1 简单前端别上、直接 `frontend-design`+pencil。说「前端生成 / 做前端页面 / 页面地图 / 意图卡 / 前端闭环」即触发。
- **`.claude/skills/{frontend-design,taste-skill}`**=前端/UI 视觉设计层（配 `frontend/` 骨架）：`taste-skill`（vendored MIT）是反 slop 前端技能（brief inference / 三档配置 / "AI tells" 黑名单 / redesign 协议 / 起飞前检查）；`frontend-design` 是**原创路由卡**（非 vendored），把 UI 活路由到 taste-skill、Claude Code 内置 frontend-design、以及**可按需安装的 MIT 插件 `ui-ux-pro-max`**（161 调色板/67 风格/按栈组件的可搜索 DB，约 10MB 故不 vendor、用 `/plugin install ui-ux-pro-max` 按需装）（**均就地引用、不拷专有正文**，保模板纯宽松），并带通用设计纪律。说「做个页面 / UI 太模板 / 重设计 / 让它好看点」即触发。
- **`.claude/skills/{webapp-testing,mcp-builder,skill-creator}`**=Claude Code 内置 skill 的**原创 pointer 卡**（就地引用内置、**不拷专有正文**，保模板纯宽松，并编码本仓特定约定）：`webapp-testing`=UI 真跑验收（Playwright 驱浏览器 + 截图，**上游探索首选 Playwright MCP `@playwright/mcp` 按需接入**，补 TDD/verify 之外的真浏览器路径；模型在回路=非确定，只探索不当闸；产物落 `_local/`）；`mcp-builder`=建 MCP server/工具（守许可闸 + 命名规约 + 契约冻结）；`skill-creator`=在本仓加/改 skill（vendor vs pointer 判许可、同步三处索引、跑 selftest）。说「验证前端 / 截图」「做个 MCP」「加个 skill」即触发。
- **`.claude/skills/database-design`**=关系型 schema 设计纪律（原创卡，配 `backend/` 骨架）：建模在前 / DDL 在后；主键策略、审计+软删（唯一索引含 `deleted`）、状态机、逻辑外键默认、业务逻辑不进触发器/存储过程、索引来自查询场景、反过度（别过早分片）。配 plan-forge `data-model` lens（设计期审）+ rubric#13（评审期）+ `docs/lessons/database.md`（陷阱真相源）。说「设计数据库 / 表结构 / schema / 数据模型 / ER 图」即触发。
- **`.claude/skills/pr-recap`**=diff→可视化高空摘要（原创卡，辅助非闸）：把 `git diff`(branch/commit/PR) 投影成 变更鸟瞰 + mermaid 架构delta/文件触达图 + 评审注意点，贴进 GitHub PR(原生渲染 mermaid)或落 `_local/`；纯 markdown + git/gh、零运行时依赖、自包含。补 codex R3(文字裁决)之外给**人**看的高空视图；**模型在回路 = 非确定，只辅助不当闸**(L25)。要 annotated-diff UI / 可分享链接按需接 Builder `visual-recap`(opt-in，L26 不绑死)。说「recap / PR 摘要 / 变更鸟瞰 / 把 diff 变可读」即触发。
- **`.claude/skills/improve-prompt`**=按模型改写提示词（原创卡，辅助非闸）：贴一段 prompt（可选给目标模型/用途）→ 推断或确认目标模型（规划/评审→Opus 5.5 · 规格清晰实现→Sonnet 5 · 长自主/多卡→Fable 5）→ 指名 Read `docs/references/claude-<model>-prompting-llms.txt`（Opus 5.5 连同基线 `opus-5` 篇）+ 跨模型最佳实践 → **两面都过**：既补该补的，也**删该删的**（为旧模型缺陷写的补偿性脚手架在新模型上常反过来伤你；每条删除须能在 reference 指出依据，指不出就不删只提问）→ 输出可复制改进版 + 逐条溯源解释、删除项单独标出；三模型之外走跨模型通用篇。另有 `opus-4-8` = 拒答回退兜底档（配回退链时才路由）。真相源 = reference 文件（本卡只编排、不复制提示技巧正文）。说「优化提示词 / 改进 prompt / improve this prompt」即触发。
- **`.claude/skills/ponytail{,-review}`**=on-demand 的 YAGNI **设计层**透镜（vendored，MIT）：写测试前审「要不要建/需不需要这层抽象或依赖」（`ponytail-review` 含 diff / 全仓两模式）。
  与代码层的 `/simplify` 分两个高度互补（task-loop 步骤 1.5 vs 3.5）；说「ponytail / 精简 / 是不是过度设计」或 `/ponytail` 即触发。不装其常驻钩子。
- **双评审流水线**（docs/DEVOPS-WORKFLOW.md §8，正交不重复）：`/security-review-local`（安全·commit 前）→ commit → codex PR（契约/工程）。

## 命令（Windows / PowerShell）
<!-- TODO：按你项目填实际命令。下面是常见骨架。 -->
- Android 工程（T0-TOOLCHAIN 落地后）：全部测试/静检 `cmd /c android\gradlew.bat -p android --offline --no-daemon :core:check`；装机包 `:app:assembleDebug`；装环境步骤见 `specs/archive/tasks/T0-TOOLCHAIN.md`
- **验收总闸门**：`scripts\verify.ps1`（确定性、无网络跑通最小闭环）
- **工作流自检**：`pwsh -File scripts\selftest.ps1`；本地跑完整 17 闸，`-Parallel` 按矩阵分片并行；CI canary 用 2 OS × 5 片。任务卡可选定向检查作 DoD，但不能替代 Tier-S 完整验收。
  `-TaskId <id>` 按卡分级验收：卡从脚本自己探测的基线提交读取（`[SELFTEST-TASKID-BASE]`；脚本没有 `-Base` 参数），按卡的 tier 与 `[GATE-MAP]` 选闸：Tier S 跑全量；Tier 1 跑底座闸加改动路径命中的路由行（有 `.ps1` 改动再加闸 7），有改动路径没有路由行、或一条改动路径也取不到时升级为全量；Tier 0 恒为底座闸、不升级。Tier 0/1 的结论是 `[SELFTEST-TIER-PASS|FAIL]`，与 `-Only`/`-Parallel` 互斥。它测的是被调用那份脚本所在的检出，卡的证据须从卡 worktree 里那份跑（L344）。省略 TaskId 保持完整默认覆盖。
- **Scope check** (changes within the card's `allow_paths`; decision core `scripts/_scope.ps1`; exits non-zero when out of scope or undecidable; never fetches): diagnostic `pwsh -NoProfile -File scripts\check-scope.ps1 -TaskId T1-FOO -Base master` (`-Local` checks the local tree). `aidlc review r3` refuses to dispatch a candidate that changes a path outside `allow_paths`. A scaffold-workflow card stopped by `-NoAutoMerge` finishes only through the `[SHIP-MANUAL-RESUME]` command it printed: the same `task.ps1 -Phase ship`, decided by fresh R3 and the exact CI workflow/run-attempt/PR/jobs identity (`docs/DEVOPS-WORKFLOW.md`).
- 依赖许可扫描（加/升级依赖后必跑）：`pwsh -File scripts\check-licenses.ps1`

## 架构大图
单用户、单设备（Android）、**local-first** 的房产巡检 App：按模板逐项走查 → 拍照（ghost overlay 对位历史机位）/ 预设短语与键盘备注（语音产品 V2）→ 生成双受众 PDF/HTML 报告（房东版含 LLM 整改建议，房客版纯客观）→ NZ 合规校验 + 48h 通知生成与送达存档。无服务端、无账号；数据全在本地（app 私有存储：SQLite + 文件系统照片/音频），备份 = 加密归档经 SAF 导出（ADR-0002）。技术路线 = **原生 Kotlin + Compose，2 模块**（ADR-0001）。

| 路径 | 职责 |
|---|---|
| `docs/inspection-app-requirements.md` | **需求真相源**（[定]=已决定 / [待]=需确认 / [验]=需 spike） |
| `docs/adr/0001–0004`, `docs/adr/0006-offline-security-backup-hardening.md`; `docs/TASK-BOARD.md` | Design decisions; the task and model routing table of the scaffold workflow, last changed 2026-11-27 (each card records its own status) |
| `android/core/` | **纯 JVM 领域**：model / db(SQLDelight ★) / template / compliance / report / backup / canon ★ |
| `android/app/` | Android 薄壳：Compose UI · CameraX · SAF · 听写（产品 V2）· PdfDocument 渲染 · WorkManager |
| `configs/compliance/` | 可更新的 NZ 合规规则配置（不硬编码；schema 含 entryPurpose，ADR-0004） |
| `prompts/remediation/` | LLM prompt + 「检查项 → 建议」种子对照表（需求 §9） |
| `data/templates/` | 巡检模板内容真相源（四类、双语、带版本号；构建期拷入 assets） |
| `docs/research/` | 竞品 UX 调研（Opus 5 产出，喂采集 UI 与模板内容卡） |

## 硬边界（不可违反）
- **永不做**（需求 §1 写死，防范围蔓延）：租金/账务 · 房客筛选/背调 · 工单派发 · 房源广告 · 押金托管 · **任何账号体系** · **任何服务端功能** · 多用户/权限 · 模板编辑器 UI。
- **local-first**：数据（SQLite + 照片/音频文件）永在本地；唯一联网点 = remediation 时调 LLM API（自己的 key，可完全跳过）；不做云账号、不做遥测。app **自己不发送**通知（只生成 + 一键复制，人工发送后回记存档）。
- **合规校验为阻断闸、不可关闭，校验阈值/开关不进设置页**（需求 §10）：4 周内不得重复 Routine（法律上限；Ingoing/Exit 不计入）· 通知提前量 ≥48h 且 ≤14 天 · 巡检落在 08:00–19:00（寄宿公寓 08:00–18:00）。设置只允许按可信来源策略手动导入规则文件，不提供直接编辑阈值或绕过校验的入口。
- **LLM 建议只进房东版**报告；定位 = 提示 + 分级（NZS 4306 思路）+ 建议找谁，**不做诊断/处方/成本估算**；报告必带免责声明。
- 隐私（Privacy Act 2020）：备份包**必加密**（含租客照片/联系方式）；租客数据设明确保留期限 + 可一键清理；`.env` 与密钥永不入库。
- 测试/verify/CI 走确定性/离线路径（LLM 调用全 mock，禁出站网络）。
- **依赖许可（见 `docs/LICENSE-POLICY.md`）**：禁 GPL/AGPL/SSPL 等 copyleft 与 non-commercial 素材；仅 MIT/BSD/Apache 等宽松；每加依赖跑 `check-licenses.ps1`。

## 关键不变量
- **检查项 ID 稳定**：历史对齐只靠 ID、不靠名字；模板带版本号——改措辞不改 ID，加项给新 ID（需求 §4）。
- **Keys and lifecycle columns**: for `MyInspectionDatabase`, the Table identity contract in `docs/DATABASE-DESIGN.md` section 3 defines each table's key and lifecycle columns (issue #601). A `generated` key is a UUIDv7 `id`, never an autoincrement integer, which blocks a later sync. A table with lifecycle `yes` has `updated_at` (UTC) and `deleted_at` (soft delete). The diagnostics database follows section 8.
- 照片/音频存**文件系统**，DB 只存相对路径 + 内容哈希，**禁 BLOB**。导入照片必存：EXIF 拍摄时间（与巡检时间分开）+ 来源标记（`camera`/`imported`）+ 内容哈希防重；**复制不移动**原文件，EXIF 旋转必须处理。
- **finalize 后原始条目只读**，只允许追加带独立时间戳的「补充说明」；导出 PDF 页脚写入该次巡检数据哈希（自证未事后修改）。
- 基线引用双轨分开存：`previous_inspection`（时间上前一次）≠ `baseline_inspection`（该 tenancy 已指定的 Ingoing 或 Routine 基线）；**Exit 默认对照 baseline**、不是上次 Routine。
- **原始音频永远保留**（识别会失败；换模型后可重跑历史音频），存照片同目录、报告里不出现。产品 V2 才启用录音/听写；V1 延后功能不删除已有音频或冻结结构。
- schema/迁移与合规校验引擎落地后登记进 `scripts/_config.ps1` FrozenPaths（`guard-frozen` 钩子拒改），演进走版本评审。

## 经验铁律（必须加载 · Tier 1 · 封顶 10 个驻留 id）
> 自净化经验系统的**必须层**：踩过且会复发的硬坑，每轮都在上下文里，**同样问题不再重导**。
> 全量见 `docs/lessons/LEDGER.md`；按需细则 `docs/lessons/<topic>.md`；流程见 `docs/LESSONS.md`。
> `scripts/lessons.ps1` 完整命令集：`add|archive|bump|check|list|promote|search`；本节超上限须淘汰最不活跃项回按需层。
> **封顶的计量单位是驻留的经验 id、不是本节的条目数**：一条写着 `[L21][L205]` 的 Markdown bullet 包含 2 个驻留 id、
> 占 2 个封顶单位；封顶要管的是驻留 id。判定核 `scripts/_lessons.ps1`，`lessons.ps1 check` 与心跳探针 5 共用。
- **[L309] 全称声称先逐例代入、再送评审**：往文档、注释、测试名或验收里写全称保证（every / never / 一律 / 不会越界 / 精确）时，先把受它管辖的既有实例和输入域边界值逐个代入核一遍，冲突的当场消解或显式豁免；数值类保证优先靠构造（守卫 + 钳位）并对编译产物实测。同一条声称连续两轮以不同形态被证伪 ⇒ 停手做实例代入表，别补第三次措辞。
- **[L165] 断言面必须恰好等于被测契约，并用「只删那一句」的变异证明它在测**：宽于契约的断言（整份 stdout ⊃ 判定行 · 本地化文案 ⊃ ASCII 哨兵 · 关键词出现次数 ⊃ 可执行命令行 · 任一非零 ⊃ 该守卫拦下）在契约还在时照样绿，契约被摘掉后又常因别的原因满足 ⇒ 静默失效。故：只比判定行 · 机检认 ASCII 哨兵（本地化文案只给人读，编码链一变即假红/假绿）· 文档契约锚到可执行命令行形态 · 「不符」用例要让被测那句**真被执行到**。**每道守卫配一枚单句删除变异，它红了才算数**。
- **[L17] `.ps1` 一律用 PowerShell 工具，不用 Bash；经 Bash 传给任何解释器的字符串也别含字面反斜杠**：Bash 工具吞的是**任何**字符串里的反斜杠层级（引号 heredoc 也不例外——`scripts\review.ps1` 到达 Python 时 `\r` 已成回车，锚点静默失配），且控制台编码与 pwsh 不同源——后者会让 `selftest.ps1` 等中文断言脚本产出**假 FAIL**，连事后核验也会被误导；异常失败先用 PowerShell 工具重跑再下结论。
- **[L97] 横切纪律行为化前先 grep 出全部权威面、一次性纳入 allow_paths**：改的是「所有面都在教的那条规则」时，教它的面（CLAUDE.md · README/操作手册 · skill · 脚本头注 · 架构图 · 各校验清单枚举）**一次扫齐再开卡**，并连同**改动文件自身的注释与卡 front-matter** 一起对齐——评审每轮只报当轮最刺眼的一处，漏一处就多打一轮。**扫描清单显式含本次 diff 改到的每个文件自身**（注释 + 失败/日志文案 + 总结行）；**失败文案不写死具体病因**（那是必然过时的正面陈述），能从现场数据动态报就动态报。这类卡 allow_paths 天然大，是横切的固有形态、非 scoping 失误；check-cards「>5 告警」对它是误报但不放宽阈值，在卡标题声明式扩尺寸即可。
- **[L196] 后台长批硬杀不执行 finally，会话续接第一步先核被测文件 SHA**：变异批/长批被会话拆除或进程树 kill 杀在「植入后、还原前」时，还原挂在 finally 上不会跑，被测文件跨会话停在变异态，git 只显示 M、肉眼难辨。故：批启动核基线 SHA、不符即中止；**每次会话续接第一步**核被测文件 SHA==上批基线，不符先从 `.bak` 还原再谈 diff/证据（判干净只认 SHA256）；批须落 per-mutation 日志，续跑只补缺失枚、不整批重来。**变异批进行中勿并行跑独立交叉复核**——复核者读到瞬态变异文件会产出自信的假阳性。
- **[L353] 名字撞上 check-secrets 的形状就改名，永不加白名单**：check-secrets 按形状判、不按含义判。被追踪路径里以 `secret` 开头的段算敏感文件；`secret`、`password`、`api-key` 这类词后面紧跟冒号或等号、再接一串像值的字符，就算赋值，代码、卡片散文、类型标注一视同仁。所以命名时就避开这两种形状（文件加前缀，如 `LocalSecretEnvelopeStore`；参数叫 `plaintext` 或 `value`），新文件与卡片文字推送前先跑 `pwsh scripts/check-secrets.ps1`。命中的不是机密时改名或改写，不加 allowlist（用户规则，2026-09-25）。
- **[L21][L205] R3 轮次先判证据真伪，修复轮也要本地对抗自检**：无裁决时先按 `review.ps1` 状态码与已保全原文分类：`[R3-NO-VERDICT-JSON]` 仍可能含真实负面 finding，须读原文并按反馈处理；`[R3-NO-OUTPUT]` 只证明没有可解析输出，不能直接推定配额故障。再在同一 worktree 独立 probe reviewer（不经 `review.ps1`、不碰 `.rounds`）并保全完整 stderr；**只有 probe/stderr 证实配额或其它外部失败，才判为评审者未真正运行、非真实评审分歧**。禁止靠反复 `ship` 烧轮次，更不得绕过 R3；若外部失败已误耗尽 cap，只能在确诊后 `ResetRounds`，随后仍须正常过 R3。一轮修 ≥3 条 finding 的修复 diff 常大于首轮实现，且「按条修不看整体」使新代码不再被任何人当新代码审——ship 前先派 fresh-context/换模型子代理只对**本轮修复 diff** 按 rubric 复核（新错误处理是否 fail-open？点名目标是否全覆盖？改动文件自身注释/文案还成立吗）。W2 五卡有四张的 R3 轮次通胀皆此模式（修复自己引入下一轮的缺陷）。
- **[L266] 体量在写 RED 之前就量，别等 ship 才发现顶破预算**：验收契约那一步就用闸门自己的尺估一次——产线 + 测试 + R4 收据合计对着 R3 的 **1000 changed-lines / 60000 字符**硬上限报预算（`review.ps1` fail-closed、只许收紧），**超过约 800 行就在动手前提出拆卡**。量晚了就只剩坏选项：ship 压力下先删注释、再打包字面量、最后开始动测试用例与变异收据。**且收据钉的是生产文件的确切 SHA-256，批后任何生产改动（哪怕纯注释）都作废整批证据**（L270）——所以「为压预算而修剪」必须发生在变异批之前。L246 管「用哪把尺量」，本条管「什么时候量」。
- **[L360] 变异运行器先证明自己能用，再拿它的结果当证据**：批前用同一写入路径把未变异文件重写一遍，要求字节不变且自检通过；实际执行的变异数必须等于声明数；只认「解析通过且点名的用例失败」为击杀，跑出解析错误（Kotlin 即编译失败）的一律作废。用脚本往自检里插过代码，先跑一枚必死的变异：若每枚都以退出码 0 存活，坏的是工具而不是代码（插入块少一个结尾换行，会把自检的汇总行吞成上一条用例的参数，自检于是永远 PASS）。

## 执行边界（AI 自主运行硬约束 · 每轮必载）
> 长自主运行里边界必须显式常驻（出处：docs/references/claude-fable-5-prompting-llms.txt「划定边界」）。经验铁律管「工具坑」，本节管「行为红线」，不重复。
- **绝对禁止（无例外）**：对共享分支 `git push --force` / `git reset --hard` / 历史改写（filter-repo/BFG；须用户明示除外）；
  用 `--no-verify`/停用钩子绕过任何闸门；把 `.env`/密钥/登录态等机密内容读出、回显、或写进提交/PR/交接文件；
  **改/删/跳过测试或弱化断言让它变绿**（那本身就是失败，永远不是修复）；**虚构机密/端点/API/约定**——真源查不到就停下问，绝不编一个填上。
- **完成与词义（防自评漂移）**：「完成」**只有一个定义 = 机检闸通过**（DoD / verify / selftest），自评「看起来好了」不算数；「清理/重构」= 行为不变且闸门前后皆绿；执行中偏离计划 → 取保守选项、记录缘由后继续；maker 与 checker（如 R3 评审）同一争点**两轮互不认可即停**、排队人裁，别无限迭代讨好评审。
- **先停下确认（难逆或范围变更）**：删远端分支/仓库（例外：`post-merge.ps1 prune` 删唯一 PR 已 MERGED 且远端 tip 仍等于该 PR head 的分支，带 lease；用户 2026-09-25 裁定）、改仓库可见性（private→public）、改 GitHub 规则集、
  卡片 `allow_paths` 之外的批量删除、动 `FrozenPaths` 冻结物（走版本评审）；**新增运行时依赖**（先提案用途/许可/更简替代，过许可闸再落 lock）；**单次提交超大 diff**（约 >200 行）而任务未明示该规模。
- **Work held by another session (L218)**: before you start, resume, split or edit a card, run `scripts/live-work.ps1 -TaskId <id>`. Before a reset, a clean or a worktree deletion, run `scripts/live-work.ps1`. If it reports a change by another session in the last 48 hours, stop and ask the user which session holds the work. Do not take it over, reset it or split it. The PreToolUse dirty-worktree hook (`.claude/hooks/guard-dirty-worktree.ps1`) asks the user before a discarding git command that it recognizes runs in a worktree with uncommitted changes. Its header comment lists those commands (reset --hard, checkout -f, restore, clean -f, stash and others); for clean -x and -X, ignored files count too. The hook asks and never refuses; like guard-frozen, it is best effort, not a gate.
- **反模式抑制（未经请求不做）**：不做防御性备份（`*.bak`/backup 分支/副本文件）；不重开用户已定的决策；
  任务外重构/清理见通用编码纪律 3/4。可逆且属原任务的动作直接做，别停下要许可。
- **Merge without R3 (owner rulings 2026-09-25 and 2026-09-26)** covered only the r5 and retire PRs of `post-merge.ps1` (scope in its header comment, refusal `[POST-MERGE-SCOPE]`). The aidlc loop opens neither, and every card PR merges only after R3.

## 约定
- 路径用 `pathlib` 绝对路径；subprocess 用参数列表 + 显式 UTF-8、禁拼 shell；错误分 retryable/non-retryable。
- **调用第三方库 API 前，按实际 pinned 版本核验用法**（Context7 MCP 取该版本文档 / 或读 `docs/references/*-llms.txt`），别凭记忆写过时/幻觉 API；R3 评审维度 #15 查版本不符。工具无关（L26）：标准=按 pinned 版本核验，Context7 是当前默认取文档实现，可换。详见 `docs/references/README.md`「动态 reference」。
- 提交前过 review 闸门；任务卡 DoD = 命令 + 退出码 + 断言。
- **GitHub operations use only the personal account set in `scripts/_config.ps1`** (never an organization account). The scaffold scripts check it through `scripts/_guard.ps1` before each gh call. aidlc does not run that check; its gh calls use the active `gh` account.
- 遇到反复出现/曾卡死的问题，先 `pwsh scripts\lessons.ps1 search <关键词>` 查经验；解决后 `add` 回总账。
- **提交不加任何 `Co-Authored-By` / AI 署名**；commit message 只写改动本身（含敏感字样或多行走 `git commit -F`，见 L2）。
- 不在仓库根/各处留生成物或临时文件：`.venv/`/`.pytest_cache/` 等已 gitignore；临时核验文件放 `.secrets/`（gitignored）用完即清。
- 本项目的 AI 工具：Claude Code（开发助手）+ codex（R3 评审席，唯一合并闸）+ 自 PR review v2 阶段 1a 起两个**建议性发现包 worker**——Anthropic `claude` CLI 发现者（订阅 OAuth，读整个包含快照树）与 DeepSeek 透镜（`DEEPSEEK_API_KEY` 调用时读取，只收 prompt）；协议见 `docs/PREREVIEW-PROTOCOL.md`，出站信任面见 `docs/TRUST-MANIFEST.md`；`/init` 与 CLAUDE.md 审查时**跳过** Cursor/Copilot 规则检查（见 L12）。

## 模型分工与交接（Opus 想 / Sonnet 做）
> 两个模型共用下面「工作准则 / 约定 / 经验铁律」，只是侧重不同——LLM 反复犯同样的错，靠这些规则拦住。
- **Opus**（`claude-opus-5-5`）= 想 / 架构 / 评审：规划 · 难逆决策 · 硬调试 · pre-merge 判断。陷阱 = 过度构建 → 重「工作准则」的极简 / 可追溯两关。（**`claude-opus-4-8` 未退休 = 兜底席位**：Fable 5.1、Fable 5、Opus 5.5 与 Opus 5 都带安全分类器，被拒后官方默认回退**按类目**改道（无推荐兜底的类目拒答维持），四者共用的官方 refusals-and-fallback 页示例选中的就是它——映射按类目而定且会变，**读响应里的 `fallback` 块判断接手者、别写死**。别把 4.8 当废档删，也别把 Opus 5 篇当废档：它是 Opus 5.5 差异页的基线层。）
- **Sonnet**（`claude-sonnet-5`）= 实现 / 验证：规格清晰的活 · 批量编辑 · 测试 · 机械重构 · 对真源核 API。陷阱 = 没读就写 → 重「先想后写」「目标驱动执行」。
- **Fable 5** (`claude-fable-5`) = long autonomous or multi-card runs: it sends independent subtasks to parallel subagents while the main line continues, and every lesson goes into the lessons chain. Use Fable **only** for a multi-card arc, work longer than one session, or vague scoping that needs autonomous breakdown. Routine clear-spec work stays with Sonnet, because Fable costs more. When to dispatch and when to reuse a long-lived subagent: `docs/references/claude-fable-5-prompting-llms.txt`. The pre-ship evidence audit of task-loop step 4.7 does not run for new cards: the aidlc loop reviews a candidate only through its configured gates.
- **大体量只读消化不进主上下文**（标准=上下文隔离，工具无关）：超长日志/构建输出/PDF/截图先在隔离上下文消化、只回传摘要/结论（**如**派子代理或第二便宜模型），别直接灌主上下文。
- **Effort**: routine model-in-the-loop steps run at low effort (Fable at low effort often beats older models at xhigh); only the most demanding work runs at xhigh. **Inside a loop or retry body the cap is high**: xhigh is for a one-off review or the hardest single point, never for a step a loop repeats. **Opus 5.5 code review starts at `medium`**: in official tests its `medium` matched or beat the `high` of Opus 5 on coding and knowledge-work evals. Early testers also report stronger reviews with fewer false positives, and at the same level it thinks more. A Tier-S or security-surface change may use `high`; `xhigh` and `max` are only for work with a measured gain (task-loop skill, section 回合何时结束). The Codex R3 effort is `formalReview.effort` in `aidlc.config.json` (default `medium`).
- **交接**：Sonnet→Opus 遇真歧义 / 重大决策 / 两次没修好的 bug；Opus→Sonnet 计划已清、活变机械；Fable→Opus 撞真难逆架构判断、Fable→Sonnet 把规格清晰子任务派子代理，活长成多卡弧则 Opus/Sonnet→Fable 上交。solo 时先按 Opus 想、再按 Sonnet 做，活超单会话/多卡就升 Fable 自驱。
- **The independent review gate is still Codex R3** (a second, independent model, not Opus reviewing itself, L26), run by `aidlc review r3` with the model pinned in `formalReview` of `aidlc.config.json`. Only while Codex is held on quota does the `formalReview` fallback, Claude Opus 5.6, review instead. **Route subagents by the kind of task, not one tier for everything**: `gpt-5.6-sol` = production-grade implementation, architecture decisions, security review and final review (no lower tier on a security surface); `gpt-5.6-terra` = repository exploration, reading docs through and large read-only digestion (with the item above: return only conclusions, do not flood the main context). **No small fast tier**: a small model does not check deeply enough for gates or security surfaces. Small clear work stays with Sonnet at low effort, or still goes to `gpt-5.6-sol`. Dispatch forms, including the `.ps1` shim trap on Windows: `docs/DELIVERY-CHAINS.md`, section "Codex 子代理派工".
- **Execution fleet of this project** (cost routing): DeepSeek V4 Pro is the default workhorse for clear-spec or mechanical cards, at the best cost. Opus 5 takes design-heavy or novel single points (camera, PDF composer, encryption format). Sonnet 5 at max effort takes standard Compose screens and mid-level logic. GPT-5.6 Terra is the mid-level backup and digests large read-only input. GPT-5.6 Luna Max takes light content and cross-checks. `docs/TASK-BOARD.md` holds the per-card first choice, backup and effort of the scaffold workflow, last changed 2026-11-27. The aidlc loop does not read that routing: the session builds a card, or an arc starts an `implementer` subagent with the `run-card` directive (`.claude/skills/aidlc-loop/arc.md`). **The R3 reviewer never writes the card it reviews**, so the review stays independent.
- **模型专属提示词细则（按需 Read，非每轮常驻）**：给某个具体 Claude 模型调提示 / 写它面向的 skill·hook·rubric 时，**指名 Read** `docs/references/claude-<model>-prompting-llms.txt`（`opus-5-5`，连同其基线 `opus-5` 一起读 / `sonnet-5` / `fable-5`；`opus-4-8` = 回退兜底档，配回退链或排查换模型作答时读）+ 跨模型 `claude-prompting-best-practices-llms.txt`；Console 侧模板/改进器见 `claude-prompting-tools-llms.txt`。这是「动态按对应模型加载对应提示词」的落地——静态 vendored、按需取，随模型出新版刷新（索引见 `docs/references/README.md`）。会话式改 prompt 入口见 `.claude/skills/improve-prompt`（贴 prompt 即改）。

## 工作准则
*（非琐碎改动一律稳健优先于求快；一行错别字之类按判断处理。）*
- **先想后写**：显式声明假设；不确定就先问，别猜着往下做；有更简单的做法就直说。
- **方法论/标准优先于工具**：定义能力/流程时写**方法论 + 标准**（工具无关），具体 skill/agent/工具作**举例 / 按需 / 当前默认**（如·若装·可选），可随时搜更优替代而不破坏定义、并把新选择记进经验库。自检：工具没了这条标准还成立吗？
- **目标驱动执行**：把命令式任务改写成可验证目标（「修 bug」→先写能复现的失败测试再让它通过）；多步任务先列 `[步骤]→验证:[检查]` 再逐步推进。
- **声明完成前先过两关**：① 每行改动可追溯到需求（顺手的无关编辑删掉）；② 资深工程师会不会嫌过度设计（会就简化）。
- Work runs through the aidlc loop (skill `aidlc-loop`), and code is written in the card worktree. The gates are the card DoD, `aidlc review r3` and the CI check `required`, which aggregates the `verify` job. Its E2E `scripts\verify.ps1` step runs unless `scripts/ci-docs-scope.ps1` reports the change as docs-only.
- 并行工具调用时把只读诊断与写操作分批（L1）；触碰冻结契约会被 `guard-frozen` 钩子拒绝（需演进走版本评审）。

---
<sub>脚手架溯源：**MyInspection** 由 devops-scaffold **v0.29.0** 生成（`ScaffoldOriginVersion`）；已裁决到的当前版本为 **v0.47.0**（`ScaffoldVersion`）。</sub>

## AI-native SDLC (aidlc)

This repository runs the AI-native SDLC loop. State lives in `.aidlc/` (main
checkout, gitignored) and is owned by the `aidlc` CLI; never edit it by hand.
Skill: `.claude/skills/aidlc-loop/SKILL.md`. Review policy: `REVIEW.md`.

### Commands
- `aidlc doctor`                       preflight: git, gh, state dir, interrupted writes
- `aidlc goal new "<request>"`         intake + routing (size, kind, target, modules)
- `aidlc next --goal <id>`             one JSON directive: the only next move
- `aidlc report --goal <id> --result <...>`  commit the outcome of that move
- `aidlc board --goal <id>`            regenerate the board view (never the truth)
- `aidlc cards validate`               card registry checks (`check-cards` compatible)
- `aidlc evals run --threshold 0.9`    continuous evals over `evals/*.json`
- `aidlc audit verify --goal <id>`     journal chain, operations, manifest, level
- `aidlc release start --goal <id>`     release attempt for the target set by `aidlc goal new --target`
- `aidlc monitor check --bands bands.yaml --data <file>`  control bands -> intent
- `aidlc orch`                         orchestrator directive: lanes, items, holds (skill `orch`)
- No `aidlc` on PATH: run `node <aidlc checkout>/bin/aidlc.js` in its place, or `npm link` in that checkout; `aidlc init` prints the path.

### Artifact chain (each stage commits what the next consumes)
intent/<slug>.md -> specs/<slug>.md -> plans/<slug>.md -> specs/tasks/<id>.md
(cards) -> diff/PR -> review verdict -> release evidence -> incident intent.
The plan is the single source of truth; cards are its machine-checkable
projection. Findings from monitoring re-enter as intent.md.

### Verifying your work
- Test: the card's `dod_command` runs the typecheck and the card's own
  tests, all green. The full suite and the build run in CI on every
  candidate; run them locally only when the change can break them in a way
  the card's tests cannot show.
- Lint: zero warnings where a lint gate exists.
Paste the DoD output before reporting a task complete. The card machine
refuses SHIP without a DoD receipt; the Stop hook only reminds.

### Hard limits
- Never weaken, skip or delete tests to go green; if a test fails, fix the code, not the test.
- "Done" has exactly one definition: the machine gate passed (DoD, review,
  CI, integrated acceptance). Green cards alone do not deliver a goal.
- No `--no-verify`; no force-push, reset --hard or history rewrite on shared
  branches; never rebase or amend receipt-bound or published history.
- Stop and confirm before hard-to-reverse actions or scope changes;
  production, tag/publish and data operations require recorded authority.
- Maker/checker deadlock: after two rounds of mutual non-acceptance, stop
  for a human ruling; do not fan out reviewers or switch accounts.
- A review ruling (`aidlc review rule`) is recorded only on the owner's instruction in the session.
- Review a candidate only through the configured gates (`aidlc review r3`,
  and `aidlc review pre` first where `preReview.command` is set); run no
  other review of it.
- After a card run starts, a session does not change the card's contract on
  its own. The owner's amendment is recorded with `aidlc card amend` and a
  stopped run continues with `aidlc card continue`, each only on the owner's
  instruction in the session or under a delegation the owner gave and the
  record names. A point the card does not cover and the owner does not amend
  becomes a follow-up issue.
- Never echo or commit secrets; never fabricate endpoints, keys or results.
- Never feed a script to an interpreter on standard input (`python -`, a
  heredoc into `node`): write it to a file outside the worktree and run the
  file.
- Leave no process running: before you report, find any process you started
  that has not ended, check it is that process, stop its tree by pid (never
  by name) and name it in the report.

### Docs
When adding, removing or renaming files, commands or flags, grep `docs/` and
`README.md` for stale references and fix them in the same commit.

### Writing density
Applies to everything written in or about this repository: chat output,
PR titles and bodies, commit messages, code comments, docs, cards, skill
files, changelog entries.

No mannered prose: metaphor or flourish in place of a direct statement, such
as "a dial worth turning" for "a parameter worth varying". It makes the
reader work harder and carries connotations the writer did not choose. When
a literal phrase is available, use it. Remove mannered prose wherever you
find it in text you are editing.

New card/doc prose, not chat/console output: STE-inspired targets. Result
first. One action or fact per sentence. At most 25 words a sentence (literal
= 1); 40 per EARS requirement. Name actors in active voice. One term per
thing. No openers or recaps. Keep needed conditions, exceptions and exact
terms over brevity. Targets, not gates or reason to rewrite old prose.