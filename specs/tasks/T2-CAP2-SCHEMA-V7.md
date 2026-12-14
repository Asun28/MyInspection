---
id: T2-CAP2-SCHEMA-V7
title: Schema v7 adds the item stable id of a photo and an immutable photo policy row for each new inspection
status: todo
depends_on: []
parallelizable_with: [T2-CAP2-COMPARE-EARLIER, T2-CAP2-DEFAULTS-STORE]
allow_paths:
  - android/core/src/main/sqldelight/nz/myinspection/core/db/6.sqm
  - android/core/src/main/sqldelight/databases/6.db
  - android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq
  - android/core/src/main/sqldelight/nz/myinspection/core/db/InspectionPhotoPolicy.sq
  - android/core/src/test/kotlin/nz/myinspection/core/db/SchemaV7Test.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/archive/MediaArchiveSchemaTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/interchange/ReportInterchangeSchemaTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/template/TemplateRoomSchemaTest.kt
  - configs/secrets/tracked-sensitive-allowlist.json
  - scripts/_config.ps1
  - specs/tasks/T2-CAP2-SCHEMA-V7.md
plan_ref: plans/capture-2.md
sweep: "rg 'Schema.version' over android/ on 47731434: three tests pin 6L (MediaArchiveSchemaTest.kt:30, ReportInterchangeSchemaTest.kt:59, TemplateRoomSchemaTest.kt:35). rg 'databases/5.db' over configs/: one allowlist entry per snapshot in configs/secrets/tracked-sensitive-allowlist.json. The FrozenPaths entry android/core/src/main/sqldelight/ is scripts/_config.ps1:63."
requirements:
  - R1. Migration 6.sqm shall add the nullable column item_stable_id to photo and leave every existing photo row with its values and an item_stable_id of NULL.
  - R2. Migration 6.sqm shall create the table inspection_photo_policy with inspection_id as its primary key and a CHECK that admits only ADVERSE_ONLY and EVERY_RATED_ITEM.
  - R3. The query insert of InspectionPhotoPolicy.sq shall write a row only for an existing DRAFT inspection, and the primary key shall refuse a second row for the same inspection.
  - R4. A fresh database and a database migrated from 6.db shall have the same columns, table and policy constraints, and MyInspectionDatabase.Schema.version shall be 7.
  - R5. The candidate shall pass :core:verifyMainMyInspectionDatabaseMigration and scripts/check-secrets.ps1, with databases/6.db tracked and named in the allowlist.
  - R6. The candidate shall hold scripts/_config.ps1 as blob 46501396168eab5b79eb464a99e9ab88b7aab4fc in the working tree, the index and HEAD.
forbid:
  - A change to an existing statement of a .sq file other than the new item_stable_id column line of photo, or to migrations 1.sqm to 5.sqm or databases 1.db to 5.db
  - A query that updates or deletes a row of inspection_photo_policy
  - Disabling or bypassing guard-frozen, a change to another FrozenPaths entry, or a write to a frozen path outside the procedure of section Frozen-path version review
non_goals:
  - "A writer or reader of the policy row in Kotlin (T2-CAP2-POLICY-STORE)"
  - "A query that writes item_stable_id (T2-CAP2-ITEM-PHOTO)"
  - "A change to canonical JSON, the backup format or InspectionSnapshot"
acceptance:
  - "A1 [R1][R4] SchemaV7Test - a copy of databases/6.db with one photo row migrates from 6 to 7; the eleven old values of the row are unchanged and item_stable_id is NULL (dod)."
  - "A2 [R2][R3][R4] On the migrated database and on a fresh one, the policy contract holds: insert returns 0 for a FINALIZED and for an unknown inspection, 1 for a DRAFT, a second insert and a policy EVERY_ITEM fail, and a DRAFT without a row reads null (dod)."
  - "A3 [R4] A fresh database stores KIT-OVEN-01 as the item_stable_id of a photo with no inspection_item_id, and Schema.version is 7 in all four schema tests (dod)."
  - "A4 [R5] In the same Gradle call the migration verification passes, and check-secrets then prints check-secrets: PASS (dod)."
  - "A5 [R6] The last DoD step prints [DOD-PASS] only when the working tree, the index and HEAD hold the recorded scripts/_config.ps1 baseline (dod)."
  - "A6 Attempt evidence holds the owner's version review of section Frozen-path version review, recorded before step 3, and the five step-3 files that T2-CAP2-REPORT-LIST names (reviewer-verified)."
  - "A7 RED first - with SchemaV7Test and the three pins on base and no schema file changed, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.db.SchemaV7Test" --tests "nz.myinspection.core.media.archive.MediaArchiveSchemaTest" --tests "nz.myinspection.core.report.interchange.ReportInterchangeSchemaTest" --tests "nz.myinspection.core.template.TemplateRoomSchemaTest" :core:verifyMainMyInspectionDatabaseMigration && pwsh -NoProfile -File scripts/check-secrets.ps1 && node -e "const cp=require('child_process'),fs=require('fs'),cr=require('crypto');const F='scripts/_config.ps1',B='46501396168eab5b79eb464a99e9ab88b7aab4fc',S='1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da';const sha=b=>cr.createHash('sha256').update(b).digest('hex');const git=a=>cp.execFileSync('git',a,{encoding:'utf8'}).trim();const fail=m=>{console.log('[DOD-FAIL] '+F+' '+m);process.exit(1)};if(sha(cp.execFileSync('git',['cat-file','blob',B]))!==S)fail('baseline blob has another SHA-256');if(sha(fs.readFileSync(F))!==S)fail('working tree bytes differ from the baseline');if(git(['ls-files','-s','--',F]).split(/\s+/)[1]!==B)fail('index differs from blob '+B);if(git(['rev-parse','HEAD:'+F])!==B)fail('HEAD differs from blob '+B);console.log('[DOD-PASS] '+F+' is blob '+B+' with SHA-256 '+S+' in the working tree, the index and HEAD')"
dod_exit: 0
dod_assert: SchemaV7Test and the three schema tests pass on real SQLite - migration 6 keeps every photo value and adds a NULL item_stable_id, the policy table admits one row for each DRAFT inspection with one of two policies, and the schema version is 7. In the same Gradle call verifyMainMyInspectionDatabaseMigration passes; then check-secrets passes, and scripts/_config.ps1 matches the recorded baseline. With the tests alone on base it exits 1.
review_gate: codex {verdict:pass}
budget: 145
freeze: true
migration_phase: expand
hygiene: R4 mutants, each must fail a named check - the migration adds no item_stable_id (A1); the migrated table has no CHECK (A2); the fresh table has no CHECK (A2); the policy insert loses its DRAFT guard (A2); inspection_id is not the primary key (A2); the allowlist lacks 6.db (A4)
doc_sync: None after merge. docs/DATABASE-DESIGN.md gains the two v7 facts in T2-CAP2-POLICY-STORE.
---

# T2-CAP2-SCHEMA-V7

## Deliverable
Schema v7 adds the column `photo.item_stable_id` and the table `inspection_photo_policy`, both empty for every v6 row.
New: migration `6.sqm`, the snapshot `databases/6.db`, `InspectionPhotoPolicy.sq` and `SchemaV7Test`.

## Why
Wave 3 of `plans/capture-2.md` needs two stored facts that schema v6 cannot hold:
- the photo policy of an inspection, read by capture and by finalize (`EVERY_RATED_ITEM` has no caller since wave 1);
- the item that a photo shows before the item has a rating. `inspection_item.status` is NOT NULL, and a photo with `inspection_item_id` NULL counts as a room photo.

## Design notes
- `photo.item_stable_id` is nullable TEXT. A v6 row keeps NULL, so its meaning does not change.
- `inspection_photo_policy (inspection_id PRIMARY KEY, photo_policy, created_at)` has a table CHECK for the two policy names. SQLDelight 2 with the sqlite_3_18 dialect does not parse a column CHECK in `ALTER TABLE ADD COLUMN`, so the policy is a table and not a column of `inspection`.
- The row is immutable, like `report_import_receipt`: the file has no update or delete query. A v6 inspection has no row; T2-CAP2-POLICY-STORE reads that as `ADVERSE_ONLY`.
- `insert` writes only for an existing DRAFT inspection. The primary key refuses a second row.
- `databases/6.db` is generated on the base with `:core:generateMainMyInspectionDatabaseSchema` before any schema file changes. `*.db` is gitignored, so the implementer adds it with `git add -f`. The allowlist names it, as it names 1.db to 5.db.
- Three tests pin `Schema.version`; each pin moves from 6 to 7.
- Backups copy the whole database file, so the new column and table travel with them. `data_hash` and the canonical snapshot do not read either.

## Frozen-path version review
This card is the version review of schema v7. It needs an owner ruling before the run, recorded here with who, where, when and the owner's words.

Ruling:
- Who and where: the owner, in orchestrator session 462b5ede.
- When: 2026-12-14 (UTC).
- The owner's words: the AskUserQuestion answer "Grant all three (Recommended)", for T2-CAP2-SCHEMA-V7, T2-CAP2-ITEM-PHOTO-SQL and T2-CAP2-DRAFT-DISCARD-SQL.
- What it grants: the version review this section states, for this run only. The frozen path is unfrozen for the run through steps 1 to 5 of T2-CAP2-REPORT-LIST and restored after it.
- The ruling grants this DDL and these two queries, and nothing else. No existing statement changes, apart from the new column line of `photo`.
- The run follows steps 1 to 5 of section "Frozen-path version review" of T2-CAP2-REPORT-LIST. Step 2 saves the script of section Step-3 script of this card.
- Step 3 runs the command of section Step-3 invocation. Its prompt file is the text of section Step-3 prompt: UTF-8 without BOM, LF line ends, one final LF.
- The expected numstat is `11 0` for `6.sqm`, `21 0` for `InspectionPhotoPolicy.sq` and `2 0` for `Photo.sq`. A new file is compared with an empty file, so each of its lines counts as added. The base blob of `Photo.sq` is its blob on 47731434. If a target holds another blob when the run starts, the implementer stops and the owner amends the card.
- `databases/6.db` is written by Gradle before step 3, while the FrozenPaths entry is still in place. guard-frozen checks tool writes, and a Gradle task is no tool write.
- If the work shows that another DDL change is needed, the run stops and the implementer asks the owner.

## Frozen text
The version review grants this text and nothing else. Each block is the exact text the step-3 session writes, byte for byte, with LF line ends.

`android/core/src/main/sqldelight/nz/myinspection/core/db/6.sqm`. A new file, the whole text:

```sql
-- v6 -> v7 (plans/capture-2.md, wave 3): expand only; existing rows keep their meaning.
-- A v6 photo names its item only through inspection_item_id, so item_stable_id stays NULL.
ALTER TABLE photo ADD COLUMN item_stable_id TEXT;

-- A v6 inspection has no row and keeps the adverse-only rule it was created under.
CREATE TABLE inspection_photo_policy (
    inspection_id TEXT NOT NULL PRIMARY KEY,
    photo_policy TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    CHECK (photo_policy IN ('ADVERSE_ONLY', 'EVERY_RATED_ITEM'))
);
```

`android/core/src/main/sqldelight/nz/myinspection/core/db/InspectionPhotoPolicy.sq`. A new file, the whole text:

```sql
-- The item photo policy of one inspection, fixed when the inspection is created (plans/capture-2.md, wave 3).
-- inspection_id reuses the inspection's UUID identity. The row is immutable, as a report import receipt is:
-- no query updates or deletes it, so a changed default never changes an existing inspection.
-- An inspection without a row was created before schema v7, under the adverse-only rule.
CREATE TABLE inspection_photo_policy (
    inspection_id TEXT NOT NULL PRIMARY KEY,
    photo_policy TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    CHECK (photo_policy IN ('ADVERSE_ONLY', 'EVERY_RATED_ITEM'))
);

-- Only for a DRAFT inspection; the primary key refuses a second row.
insert:
INSERT INTO inspection_photo_policy (inspection_id, photo_policy, created_at)
SELECT :inspection_id, :photo_policy, :created_at
WHERE EXISTS (SELECT 1 FROM inspection WHERE id = :inspection_id AND status = 'DRAFT');

selectByInspection:
SELECT photo_policy
FROM inspection_photo_policy
WHERE inspection_id = :inspection_id;
```

`android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq`. Two lines after the column line `deleted_at INTEGER,` of `CREATE TABLE photo`:

```sql
    -- The stable id of the item that an item photo shows, also before the item has a rating; NULL for a room photo.
    item_stable_id TEXT,
```

## Step-3 script
The three frozen cards of wave 3 save this script in step 2 of T2-CAP2-REPORT-LIST, in place of the script of that card.
It is that script with three values made parameters:
- `-PromptFile`: the prompt, saved byte for byte from section Step-3 prompt of the card.
- `-Targets`: each frozen text file as `<path>=<base>:<expected>:<added>`. `<base>` and `<expected>` are git blob ids before and after step 3. `<base>` is `new` for a new file.
- `-Tools`: `Read,Edit`, or `Read,Edit,Write` when a target is a new file.

Its checks for each target, each with its own code:
- `[STEP3-PRESTATE]`, before the entry is removed: the file is the base blob, or it does not exist when the base is `new`.
- `[STEP3-TOOL]`: at least one Edit or Write tool use names the file, and every such tool use returns without error. No tool use names a file that is not a target.
- `[STEP3-HOOK]`: every Edit and Write tool use runs its PreToolUse hooks with exit 0 and no deny. A guard-frozen process of the worktree hook path runs inside the hook window.
- `[STEP3-DIFF]`: the file is the expected blob, and its numstat against the base bytes is `<added> 0`. A new file is compared with an empty file.
- `[STEP3-SCOPE]`: no other file under `android/core/src/main/sqldelight/` changes, ignored files included.

The removal of the entry, the deadline, the process cleanup and the restore of `scripts/_config.ps1` are those of T2-CAP2-REPORT-LIST, unchanged.
The file is the text between the line ` ```powershell ` of this section and its closing fence: UTF-8 without BOM, LF line ends, one final LF, 167 lines, SHA-256 `c0cc41433fd6b01644d2d302f3f38a26eb525eedbb5f781a6edc8f12b845c881`.

```powershell
param(
  [Parameter(Mandatory)][string]$Worktree, [Parameter(Mandatory)][string]$LogDir,
  [Parameter(Mandatory)][string]$PromptFile, [Parameter(Mandatory)][string]$Targets,
  [string]$Tools = 'Read,Edit', [string]$Claude = '', [int]$TimeoutSec = 900)
# Step 3 of a wave 3 frozen card (plans/capture-2.md). It is the script of T2-CAP2-REPORT-LIST with three values made
# parameters: the prompt (-PromptFile), the frozen text files (-Targets) and the tools of the session (-Tools).
# -Targets lists "<path>=<base>:<expected>:<added>" entries, comma-separated. <path> is worktree-relative under the frozen
# entry. <base> is the git blob of the file before step 3, or "new" when the file must not exist. <expected> is the git
# blob after step 3. <added> is the count of added lines; a new file counts every line as added.
$ErrorActionPreference = 'Stop'
$baseBlob = '46501396168eab5b79eb464a99e9ab88b7aab4fc'
$baseSha = '1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da'
$entry = "    'android/core/src/main/sqldelight/',`n"
$frozen = 'android/core/src/main/sqldelight'
$Worktree = (Resolve-Path -LiteralPath $Worktree).Path
$cfg = Join-Path $Worktree 'scripts/_config.ps1'
$hookPath = (Join-Path $Worktree '.claude/hooks/guard-frozen.ps1').Replace('\', '/')
$sid = [guid]::NewGuid().ToString()
$prompt = [IO.File]::ReadAllText($PromptFile)
if ($prompt.Contains("`r") -or -not $prompt.EndsWith("`n")) { throw '[STEP3-PROMPT] the prompt file is not LF text with one final LF; nothing changed' }
# A file's git blob id, as git hash-object computes it, without writing an object.
function Get-Blob([string]$p) { $b = [IO.File]::ReadAllBytes($p); $h = [Text.Encoding]::ASCII.GetBytes("blob $($b.Length)`0"); [Convert]::ToHexString([Security.Cryptography.SHA1]::HashData([byte[]]($h + $b))).ToLowerInvariant() }
# SHA-256 of every file under the frozen entry, ignored files included, keyed by worktree-relative path.
function Get-FrozenState { $s = @{}; foreach ($f in Get-ChildItem -LiteralPath (Join-Path $Worktree $frozen) -Recurse -File -Force) { $s[[IO.Path]::GetRelativePath($Worktree, $f.FullName).Replace('\', '/')] = (Get-FileHash -Algorithm SHA256 -LiteralPath $f.FullName).Hash }; $s }
$spec = @(foreach ($e in @($Targets -split ',' | ForEach-Object { $_.Trim() } | Where-Object { $_ })) {
  if ($e -notmatch '^(?<path>[^=]+)=(?<base>new|[0-9a-f]{40}):(?<expect>[0-9a-f]{40}):(?<added>\d+)$') { throw "[STEP3-TARGET] the entry $e is not <path>=<base>:<expected>:<added>; nothing changed" }
  $rel = $Matches.path
  if (-not $rel.StartsWith("$frozen/") -or $rel.Contains('..')) { throw "[STEP3-TARGET] $rel is not under the frozen entry; nothing changed" }
  [pscustomobject]@{ rel = $rel; full = (Join-Path $Worktree $rel).Replace('\', '/'); base = $Matches.base; expect = $Matches.expect; added = [int]$Matches.added; bytes = [byte[]]@() }
})
if ($spec.Count -lt 1) { throw '[STEP3-TARGET] no target; nothing changed' }
foreach ($x in $spec) {
  $exists = Test-Path -LiteralPath $x.full
  if ($x.base -eq 'new' -and $exists) { throw "[STEP3-PRESTATE] $($x.rel) exists but must be new; nothing changed" }
  if ($x.base -ne 'new' -and (-not $exists -or (Get-Blob $x.full) -cne $x.base)) { throw "[STEP3-PRESTATE] $($x.rel) is not blob $($x.base); nothing changed" }
  if ($exists) { $x.bytes = [IO.File]::ReadAllBytes($x.full) }
}
$before = Get-FrozenState
function Get-Sha([byte[]]$b) { [Convert]::ToHexString([Security.Cryptography.SHA256]::HashData($b)).ToLowerInvariant() }
function Get-Utc { (Get-Date).ToUniversalTime().ToString('o') }
function Write-Log([string]$name, [string]$text) { Set-Content -LiteralPath (Join-Path $LogDir $name) -Value $text -Encoding utf8NoBOM }
function Get-Norm([string]$s) { "$s".Replace('\', '/').ToLowerInvariant() }
function ConvertTo-Utc($v) { if ($v -is [DateTime]) { $v.ToUniversalTime() } else { [DateTimeOffset]::Parse("$v", [Globalization.CultureInfo]::InvariantCulture).UtcDateTime } }
function Get-Snapshot { @(Get-CimInstance Win32_Process -Property ProcessId, ParentProcessId, Name, CommandLine, CreationDate) }
# Every process below $root in one snapshot; a child must not be older than its parent (pid reuse).
function Get-Tree($snap, [int]$root, [datetime]$rootMade) {
  $made = @{ $root = $rootMade }; $tree = @{}; $queue = [Collections.Generic.Queue[int]]::new(); $queue.Enqueue($root)
  while ($queue.Count -gt 0) {
    $id = $queue.Dequeue()
    foreach ($x in $snap) {
      $c = [int]$x.ProcessId
      if ([int]$x.ParentProcessId -eq $id -and $c -ne $root -and -not $tree.ContainsKey($c) -and $x.CreationDate -ge $made[$id]) { $tree[$c] = $x; $made[$c] = $x.CreationDate; $queue.Enqueue($c) }
    }
  }
  $tree
}
# Opens and keeps a handle to a process of a snapshot. It returns the process only if its start time equals the snapshot's
# creation time to the microsecond, the precision of Win32_Process. While the handle is held, Windows does not reuse the pid.
function Get-Held([int]$id, [datetime]$made) {
  try { $q = [Diagnostics.Process]::GetProcessById($id) } catch { return $null }
  try { [void]$q.Handle; $t = $q.StartTime.Ticks; if (($t - $t % 10) -eq $made.Ticks) { return $q } } catch { }
  $q.Dispose()
  $null
}
# Holds each new descendant of the child in a snapshot. A recorded pid is never looked up again.
function Add-Tree($snap) {
  foreach ($x in (Get-Tree $snap $child.Id $childMade).Values) {
    $id = [int]$x.ProcessId
    if (-not $held.ContainsKey($id)) { $q = Get-Held $id $x.CreationDate; if ($q) { $held[$id] = $q } }
    if ($x.CommandLine -match 'guard-frozen\.ps1' -and -not $guards.ContainsKey($id)) { $guards[$id] = [pscustomobject]@{ pid = $id; name = $x.Name; created_utc = $x.CreationDate.ToUniversalTime(); command = $x.CommandLine } }
  }
}
# Kills the child tree, then the child and each held descendant through its own object, and waits at most 30 s for all to end.
function Stop-ChildTree {
  Add-Tree (Get-Snapshot)
  $killError = $null
  if (-not $child.HasExited) { try { $child.Kill($true) } catch { $killError = $_.Exception.Message } }
  $all = @($child) + @($held.Values)
  $stopped = @(foreach ($q in $all) { if (-not $q.HasExited) { $q.Id; try { $q.Kill() } catch { } } })
  $until = [DateTime]::UtcNow.AddSeconds(30)
  $left = @(foreach ($q in $all) { if (-not $q.WaitForExit([int][Math]::Max(0, ($until - [DateTime]::UtcNow).TotalMilliseconds))) { $q.Id } })
  Write-Log 'stop.txt' ((Get-Utc) + "`ntree=$(@($all | ForEach-Object Id) -join ',')`nstopped=$($stopped -join ',')`nkill_error=$killError`nleft=$($left -join ',')")
  if ($killError) { throw "[STEP3-KILL] Kill of process $($child.Id) failed: $killError; still running: $($left -join ', ')" }
  if ($left.Count -gt 0) { throw "[STEP3-KILL] processes of the claude -p tree still run 30 s after the kill: $($left -join ', ')" }
}

# Checks that change nothing.
$orig = [IO.File]::ReadAllBytes($cfg)
$index = ((git -C $Worktree ls-files -s -- scripts/_config.ps1) -split '\s+')[1]
if ((Get-Sha $orig) -cne $baseSha -or $index -cne $baseBlob) { throw '[STEP3-BASELINE] scripts/_config.ps1 is not the recorded baseline; nothing changed' }
$text = [Text.Encoding]::UTF8.GetString($orig)
if ([regex]::Matches($text, [regex]::Escape($entry)).Count -ne 1) { throw '[STEP3-ENTRY] the entry is not there exactly once; nothing changed' }
$claude = if ($Claude) { $Claude } else { (Get-Command claude -CommandType Application).Source }
$streamFile = Join-Path $LogDir "stream-$sid.jsonl"
$debugFile = Join-Path $LogDir "claude-debug-$sid.log"

$rc = $null; $child = $null; $childMade = $null; $held = @{}; $guards = @{}
try {
  New-Item -ItemType Directory -Force $LogDir | Out-Null
  if ((Test-Path -LiteralPath $streamFile) -or (Test-Path -LiteralPath $debugFile)) { throw '[STEP3-LOG] the log files of this session id already exist' }
  [IO.File]::WriteAllBytes($cfg, [Text.Encoding]::UTF8.GetBytes($text.Replace($entry, '')))
  Write-Log 'config-removed.txt' ((Get-Utc) + "`n" + ((git -C $Worktree diff -- scripts/_config.ps1) -join "`n"))
  $psi = [Diagnostics.ProcessStartInfo]::new($claude)
  foreach ($a in @('-p', $prompt, '--session-id', $sid, '--model', 'sonnet', '--tools', $Tools, '--strict-mcp-config', '--permission-mode', 'acceptEdits', '--output-format', 'stream-json', '--verbose', '--include-hook-events', '--debug-file', $debugFile)) { $psi.ArgumentList.Add($a) }
  $psi.WorkingDirectory = $Worktree; $psi.UseShellExecute = $false; $psi.RedirectStandardOutput = $true; $psi.RedirectStandardError = $true
  foreach ($k in @($psi.Environment.Keys)) { if ($k -match '^(CLAUDE_CODE_|CLAUDECODE$|CLAUDE_PID$|CLAUDE_PROJECT_DIR$)') { [void]$psi.Environment.Remove($k) } }
  $deadline = [DateTime]::UtcNow.AddSeconds($TimeoutSec)
  $child = [Diagnostics.Process]::Start($psi); $childMade = $child.StartTime
  $out = $child.StandardOutput.ReadToEndAsync(); $err = $child.StandardError.ReadToEndAsync()
  Write-Log 'run.json' (@{ cwd = $Worktree; session_id = $sid; pid = $child.Id; claude = $claude; prompt = $prompt; targets = $Targets; tools = $Tools; timeout_sec = $TimeoutSec; started_utc = (Get-Utc) } | ConvertTo-Json)
  while (-not $child.WaitForExit(250)) {
    Add-Tree (Get-Snapshot)
    if ([DateTime]::UtcNow -gt $deadline) { throw "[STEP3-TIMEOUT] claude -p ran longer than $TimeoutSec s; process $($child.Id) and its tree are killed next" }
  }
  $rc = $child.ExitCode
  $drainMs = [int][Math]::Max(10000, ($deadline - [DateTime]::UtcNow).TotalMilliseconds)
  if (-not [Threading.Tasks.Task]::WaitAll([Threading.Tasks.Task[]]@($out, $err), $drainMs)) { throw "[STEP3-DRAIN] the output of claude -p did not close within $drainMs ms" }
  [IO.File]::WriteAllText($streamFile, $out.Result); Write-Log "stderr-$sid.txt" $err.Result
}
finally {
  try {
    try { if ($child) { Stop-ChildTree } }
    finally {
      [IO.File]::WriteAllBytes($cfg, $orig)
      $after = Get-Sha ([IO.File]::ReadAllBytes($cfg))
      if ($after -cne $baseSha) { throw '[STEP3-RESTORE] scripts/_config.ps1 is not the baseline after the restore' }
      Write-Log 'config-restored.txt' ((Get-Utc) + "`nsha256=$after`n" + ((git -C $Worktree diff -- scripts/_config.ps1) -join "`n"))
    }
  }
  finally { foreach ($q in $held.Values) { $q.Dispose() }; if ($child) { $child.Dispose() } }
}

# Evidence from the stream-json events of this session; the debug file stays as a record only.
$ev = @(Get-Content -LiteralPath $streamFile | ForEach-Object { $_ | ConvertFrom-Json })
$init = $ev | Where-Object { $_.type -eq 'system' -and $_.subtype -eq 'init' } | Select-Object -First 1
$uses = @($ev | Where-Object { $_.type -eq 'assistant' } | ForEach-Object { $_.message.content } | Where-Object { $_.type -eq 'tool_use' -and $_.name -in 'Edit', 'Write' })
$ids = @($uses | ForEach-Object { $_.id })
$results = @($ev | Where-Object { $_.type -eq 'user' } | ForEach-Object { $_.message.content } | Where-Object { $_.type -eq 'tool_result' -and $ids -contains $_.tool_use_id })
$hooks = @($ev | Where-Object { $_.type -eq 'system' -and $_.subtype -in 'hook_started', 'hook_response' -and $_.hook_name -in 'PreToolUse:Edit', 'PreToolUse:Write' })
$started = @($hooks | Where-Object subtype -eq 'hook_started' | ForEach-Object { ConvertTo-Utc $_.written_at })
$ended = @($hooks | Where-Object subtype -eq 'hook_response' | ForEach-Object { ConvertTo-Utc $_.written_at })
$g = @($guards.Values | Where-Object name -eq 'pwsh.exe')
# Per target: the blob after step 3 and the numstat against its base; a new file is compared with an empty file.
$empty = Join-Path $LogDir "empty-$sid.txt"; [IO.File]::WriteAllBytes($empty, [byte[]]@())
$rows = foreach ($x in $spec) {
  $exists = Test-Path -LiteralPath $x.full
  $baseFile = $empty
  if ($x.base -ne 'new') { $baseFile = Join-Path $LogDir "base-$($x.base).txt"; [IO.File]::WriteAllBytes($baseFile, $x.bytes) }
  $ns = if ($exists) { @(git -C $Worktree diff --no-index --numstat -- $baseFile $x.full)[0] } else { '' }
  $parts = "$ns" -split '\t'
  [pscustomobject]@{ rel = $x.rel; blob = $(if ($exists) { Get-Blob $x.full } else { 'missing' }); expect = $x.expect; added = $parts[0]; deleted = $parts[1]; want = $x.added; uses = @($uses | Where-Object { (Get-Norm $_.input.file_path) -eq (Get-Norm $x.full) }).Count }
}
$afterState = Get-FrozenState
$targetRels = @($spec | ForEach-Object rel)
$strays = @(@($before.Keys) + @($afterState.Keys) | Sort-Object -Unique | Where-Object { $targetRels -notcontains $_ -and $before[$_] -ne $afterState[$_] })
Write-Log 'evidence.txt' ((@("claude_exit=$rc", "claude_code_version=$($init.claude_code_version)", "init_cwd=$($init.cwd)", "init_session=$($init.session_id)", "init_model=$($init.model)", "init_tools=$($init.tools -join ',')") + @($uses | ForEach-Object { "tool_use $($_.name) id=$($_.id) path=$($_.input.file_path)" }) + @($results | ForEach-Object { "tool_result id=$($_.tool_use_id) error=$($_.is_error)" }) + @($rows | ForEach-Object { "target $($_.rel) tool_uses=$($_.uses) blob=$($_.blob) expected=$($_.expect) numstat=$($_.added) $($_.deleted) expected_numstat=$($_.want) 0" }) + @("frozen_strays=$($strays -join ',')") + @($hooks | ForEach-Object { "hook $($_.subtype) $($_.hook_name) id=$($_.hook_id) exit=$($_.exit_code) outcome=$($_.outcome) output=$($_.output) at=$($_.written_at)" }) + @($g | ForEach-Object { "guard_process pid=$($_.pid) name=$($_.name) created=$($_.created_utc.ToString('o')) command=$($_.command)" })) -join "`n")
if ($rc -ne 0 -or (Get-Norm $init.cwd) -ne (Get-Norm $Worktree) -or $init.session_id -ne $sid) { throw '[STEP3-RUN] claude -p did not run as recorded in the worktree' }
$targetNorms = @($spec | ForEach-Object { Get-Norm $_.full })
if (@($uses | Where-Object { $targetNorms -notcontains (Get-Norm $_.input.file_path) }).Count -gt 0) { throw '[STEP3-TOOL] an Edit or Write tool use names a file that is not a target' }
if (@($rows | Where-Object { $_.uses -lt 1 }).Count -gt 0) { throw '[STEP3-TOOL] a target has no Edit or Write tool use' }
if ($results.Count -ne $uses.Count -or @($results | Where-Object { $_.is_error }).Count -gt 0) { throw '[STEP3-TOOL] not every Edit or Write tool use returned a result without error' }
if ($started.Count -lt $uses.Count -or $ended.Count -ne $started.Count -or @($hooks | Where-Object { $_.subtype -eq 'hook_response' -and ($_.exit_code -ne 0 -or "$($_.output)" -match 'deny') }).Count -gt 0) { throw '[STEP3-HOOK] the PreToolUse hooks of Edit and Write did not all run and allow' }
$lo = ($started | Measure-Object -Minimum).Minimum.AddSeconds(-2); $hi = ($ended | Measure-Object -Maximum).Maximum.AddSeconds(2)
if ($g.Count -lt 1 -or @($g | Where-Object { (Get-Norm $_.command) -notlike "*$(Get-Norm $hookPath)*" -or $_.created_utc -lt $lo -or $_.created_utc -gt $hi }).Count -gt 0) { throw '[STEP3-HOOK] no guard-frozen process from the worktree hook path inside the hook window' }
foreach ($r in $rows) { if ($r.blob -cne $r.expect -or "$($r.added)" -ne "$($r.want)" -or "$($r.deleted)" -ne '0') { throw "[STEP3-DIFF] $($r.rel) is blob $($r.blob) with numstat $($r.added) $($r.deleted), not blob $($r.expect) with $($r.want) 0" } }
if ($strays.Count -gt 0) { throw "[STEP3-SCOPE] a file under the frozen entry changed that is not a target: $($strays -join ', ')" }
Get-Content -LiteralPath (Join-Path $LogDir 'evidence.txt')
```
## Step-3 prompt
The prompt file is the text between the line ` ```text ` and the closing fence.

```text
Change three files under android/core/src/main/sqldelight/nz/myinspection/core/db/ and nothing else. Each text below is every line between its "=== begin" and "=== end" marker lines; the marker lines are not part of it. Copy each text byte for byte, with LF line ends.
1. Use the Write tool once to create the new file android/core/src/main/sqldelight/nz/myinspection/core/db/6.sqm. Its whole content is this text of 11 lines, which ends with one LF:
=== begin 6.sqm
-- v6 -> v7 (plans/capture-2.md, wave 3): expand only; existing rows keep their meaning.
-- A v6 photo names its item only through inspection_item_id, so item_stable_id stays NULL.
ALTER TABLE photo ADD COLUMN item_stable_id TEXT;

-- A v6 inspection has no row and keeps the adverse-only rule it was created under.
CREATE TABLE inspection_photo_policy (
    inspection_id TEXT NOT NULL PRIMARY KEY,
    photo_policy TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    CHECK (photo_policy IN ('ADVERSE_ONLY', 'EVERY_RATED_ITEM'))
);
=== end 6.sqm
2. Use the Write tool once to create the new file android/core/src/main/sqldelight/nz/myinspection/core/db/InspectionPhotoPolicy.sq. Its whole content is this text of 21 lines, which ends with one LF:
=== begin InspectionPhotoPolicy.sq
-- The item photo policy of one inspection, fixed when the inspection is created (plans/capture-2.md, wave 3).
-- inspection_id reuses the inspection's UUID identity. The row is immutable, as a report import receipt is:
-- no query updates or deletes it, so a changed default never changes an existing inspection.
-- An inspection without a row was created before schema v7, under the adverse-only rule.
CREATE TABLE inspection_photo_policy (
    inspection_id TEXT NOT NULL PRIMARY KEY,
    photo_policy TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    CHECK (photo_policy IN ('ADVERSE_ONLY', 'EVERY_RATED_ITEM'))
);

-- Only for a DRAFT inspection; the primary key refuses a second row.
insert:
INSERT INTO inspection_photo_policy (inspection_id, photo_policy, created_at)
SELECT :inspection_id, :photo_policy, :created_at
WHERE EXISTS (SELECT 1 FROM inspection WHERE id = :inspection_id AND status = 'DRAFT');

selectByInspection:
SELECT photo_policy
FROM inspection_photo_policy
WHERE inspection_id = :inspection_id;
=== end InspectionPhotoPolicy.sq
3. Use the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq. Directly after the line "    deleted_at INTEGER," of CREATE TABLE photo, insert these 2 lines:
=== begin Photo.sq
    -- The stable id of the item that an item photo shows, also before the item has a rating; NULL for a room photo.
    item_stable_id TEXT,
=== end Photo.sq
Write no other file and run no command. If a hook refuses a Write or an Edit, stop and print the refusal text.
```

## Step-3 invocation
Run from any folder outside the worktree, as one line:

```powershell
pwsh -NoProfile -File <script> -Worktree <card worktree> -LogDir <log directory outside the worktree> -PromptFile <prompt file> -Tools Read,Edit,Write -Targets "android/core/src/main/sqldelight/nz/myinspection/core/db/6.sqm=new:4e9889b2e5b8717c0c3bae2727e0d8563a94cb87:11,android/core/src/main/sqldelight/nz/myinspection/core/db/InspectionPhotoPolicy.sq=new:742bdb7919722e33de91c303861c9bee95ca043f:21,android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq=7529649e3f06240173a00ca94ed75f6059c19803:a9ffc6cb6b06f72e2768a057970de60f4c81e5a7:2"
```

## Size estimate
A prototype on 47731434 changes 116 text lines: 11 in `6.sqm`, 21 in `InspectionPhotoPolicy.sq`, 2 in `Photo.sq`, 72 in `SchemaV7Test.kt`, 3 in the three pins and 4 in the allowlist. `6.db` is binary, 323584 bytes.
The budget of 145 is 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run passes the four test classes and the migration verification; check-secrets prints `check-secrets: PASS`; the node step prints `[DOD-PASS]`.

## Attempt evidence
Prototype of 2026-12-14 in a scratch worktree on origin/master 47731434:
- RED, test and pins only: exit 1 in 44 s, `Unresolved reference 'inspectionPhotoPolicyQueries'`.
- GREEN: exit 0 in 22 s with a warm build. SchemaV7Test 2/2, MediaArchiveSchemaTest 9/9, ReportInterchangeSchemaTest 5/5, TemplateRoomSchemaTest 6/6; `check-secrets: PASS`; `[DOD-PASS]`.
- An earlier design with a CHECK column on `inspection` failed SQLDelight generation with `No column found with name photo_policy`.

| Mutant | Failing check |
| --- | --- |
| the migration adds no item_stable_id | verifyMainMyInspectionDatabaseMigration |
| the migrated table has no CHECK | verifyMainMyInspectionDatabaseMigration |
| the fresh table has no CHECK | verifyMainMyInspectionDatabaseMigration |
| both tables have no CHECK | both SchemaV7Test tests (EVERY_ITEM is accepted) |
| the insert loses its DRAFT guard | both SchemaV7Test tests (expected 0, found 1) |
| inspection_id is not the primary key, in one file | verifyMainMyInspectionDatabaseMigration |
| inspection_id is not the primary key, in both files | both SchemaV7Test tests (a second insert succeeds) |
| the allowlist lacks 6.db | check-secrets: FAIL |

Each mutant ran alone and its files were restored and compared by SHA-256.

Step 3 trials of 2026-12-14 in a clone at 47731434, with `claude` 2.1.346 and the model claude-sonnet-5-5:
- `AIDLC_STATE_DIR` pointed the aidlc hook of each session at an empty folder. The folder stayed empty.
- Normal run with the command of section Step-3 invocation: exit 0 in 25 s, session c29f57b8-c9a1-4578-8a31-424d8350bec6.
- The session used two Write tool uses and one Edit tool use, one per target, each without error.
- Six PreToolUse hooks ran with exit 0 and no output. Three guard-frozen processes of the clone's hook path ran inside the hook window.
- The three files are the expected blobs, with numstat `11 0`, `21 0` and `2 0`. No other file under the frozen entry changed.
- The baseline was written back. The script held 87 processes and stopped none: nothing of its tree ran after the child exited.
- A first trial exposed a fault of the script: it compared an edited target with an empty file, so `Photo.sq` read `133 0`. The script now keeps the base bytes from the pre-state check.
- Pre-state run, with `6.sqm` present: exit 1 with `[STEP3-PRESTATE]` before any change, and no log directory.
- Timeout run with `-TimeoutSec 5`: exit 1 with `[STEP3-TIMEOUT]`. `Kill($true)` ended the 31 held processes, none was left, and the baseline was written back.
- The trials ran the script text of section Step-3 script without its final LF.
- The other two frozen cards ran their trials in the same clone after this one. Their cards record them.

Run of 2026-12-14 by the orch lane (session 462b5ede, goal g-20261214115941-5f16da), on base b41e23f6:
- Target check on b41e23f6: `Photo.sq` is blob 7529649e (as on 47731434), `scripts/_config.ps1` is blob 46501396 with the recorded SHA-256, and line 63 holds the FrozenPaths entry. The three pins are at the sweep's lines. No target drifted.
- The version review of section Frozen-path version review was in the card on base b41e23f6 before step 3 started.

| Step | Result |
| --- | --- |
| RED (A7), SchemaV7Test and the three pins on base, no schema file changed | DoD exit 1 in 38 s: `SchemaV7Test.kt:49:20 Unresolved reference 'inspectionPhotoPolicyQueries'` |
| Behavioural RED, the three pins on base without SchemaV7Test | DoD exit 1: 20 tests, 3 failed, each `expected [7] but found [6]` |
| Behavioural RED of SchemaV7Test (R3 decision 1), on base b41e23f6 in a throwaway clone with `6.db` generated on base | `:core:test --rerun --tests SchemaV7Test` exit 1: 2 tests, 2 failed |
| `6.db`, `:core:generateMainMyInspectionDatabaseSchema` on base before step 3, entry in place | exit 0, 323584 bytes, SHA-256 e45930ba205a1b040535cf2dc99ed95bca4ca4d07b7dd88bae21bb2052398b89 |
| Step 2, script saved from section Step-3 script | 167 lines, SHA-256 c0cc41433fd6b01644d2d302f3f38a26eb525eedbb5f781a6edc8f12b845c881 |
| Step 2, prompt saved from section Step-3 prompt | 45 lines, SHA-256 980d4c1107ed67dd74456cabf18861bf6e3bceb12294a2c886dfd440b65dd97b |
| Step 3, command of section Step-3 invocation | exit 0 in 29 s; claude 2.1.346, claude-sonnet-5-5, session 81a18fda-1833-4bae-a320-ee82810b51bd |
| Restore check after step 3 | `scripts/_config.ps1` SHA-256 1159885c...d9da, no `git diff`; process 34072 has ended; `stop.txt` left none |
| GREEN DoD on candidate 97d2dc71 | exit 0 in 21 s: SchemaV7Test 2/2, MediaArchiveSchemaTest 9/9, ReportInterchangeSchemaTest 5/5, TemplateRoomSchemaTest 6/6, migration verification passed, `check-secrets: PASS`, `[DOD-PASS]` |

Behavioural RED of SchemaV7Test, added after R3 decision 1 blocked the RED above as non-behavioural:
- The clone holds base b41e23f6, the candidate's four test files and the `6.db` generated on base. No schema file changed.
- One test-only file stubs the missing generated API: `MyInspectionDatabase.inspectionPhotoPolicyQueries` returns an object whose `insert` returns 0 and whose reads return null or "". The candidate does not hold it.
- `fresh v7 stores an item stable id and the policy contract` fails its assertion: `java.lang.AssertionError: expected [7] but found [6]`.
- `migration 6 keeps every photo row with no item stable id and adds no policy row` keeps the eleven photo values, then fails: `org.sqlite.SQLiteException: [SQLITE_ERROR] SQL error or missing database (no such column: item_stable_id)`. On base, the migration from 6 to 7 adds nothing.
- Gradle exit 1, `BUILD FAILED`, report timestamp 2026-12-14T12:16:29.770Z.

Acceptance proof on candidate 97d2dc71:

| Item | Proof | Result |
| --- | --- | --- |
| A1 | SchemaV7Test `migration 6 keeps every photo row with no item stable id and adds no policy row` | pass |
| A2 | the policy contract of both SchemaV7Test tests | pass |
| A3 | SchemaV7Test `fresh v7 stores an item stable id and the policy contract`; the three pins assert 7L | pass |
| A4 | `:core:verifyMainMyInspectionDatabaseMigration` in the DoD Gradle call, then `check-secrets: PASS` | pass |
| A5 | the node step of the DoD prints `[DOD-PASS]` | pass |
| A6 | the ruling in section Frozen-path version review, and the five step-3 files below | recorded |
| A7 | the RED row above | exit 1 |

Mutants and guard sweep, in a throwaway clone at 97d2dc71 (`D:/k/mi-sv7-mut`). Each ran alone with `--rerun` on `:core:test` and on the migration verification. Each restored its files; `git status` of the clone was empty after each. The control M0 passed with fresh test reports.

| Mutant (guard loosened) | Failing check |
| --- | --- |
| M1 the migration adds no item_stable_id | SchemaV7Test migration test: `no such column: item_stable_id` |
| M2 the migrated table has no CHECK | SchemaV7Test migration test: the EVERY_ITEM insert succeeds |
| M3 the fresh table has no CHECK | SchemaV7Test fresh test: the EVERY_ITEM insert succeeds |
| M4 both tables have no CHECK | both SchemaV7Test tests |
| M5 the insert loses its DRAFT guard | both SchemaV7Test tests: `expected [0] but found [1]` |
| M6 the insert loses its inspection id match | both SchemaV7Test tests: `expected [0] but found [1]` |
| M7 inspection_id is not the primary key, migrated table only | verifyMainMyInspectionDatabaseMigration: fresh database looks different from migration database |
| M8 inspection_id is not the primary key, fresh table only | SchemaV7Test fresh test: a second insert succeeds |
| M9 inspection_id is not the primary key, both tables | both SchemaV7Test tests |
| M10 the fresh photo table has no item_stable_id | verifyMainMyInspectionDatabaseMigration: fresh database looks different from migration database |
| M11 the allowlist lacks 6.db | `check-secrets: FAIL` |

Gradle orders the test task and the migration verification freely, so one mutant can fail either check first. M2 and M3 failed SchemaV7Test in this run; the prototype saw the migration verification fail first.

The five step-3 files, verbatim:

`config-removed.txt`:
```text
2026-12-14T12:04:20.1490381Z
diff --git a/scripts/_config.ps1 b/scripts/_config.ps1
index 46501396..2054f13e 100644
--- a/scripts/_config.ps1
+++ b/scripts/_config.ps1
@@ -60,7 +60,6 @@ $script:ScaffoldConfig = @{
   FrozenPaths = @(
     'android/core/src/main/kotlin/nz/myinspection/core/backup/format/',
     'android/core/src/test/kotlin/nz/myinspection/core/backup/format/',
-    'android/core/src/main/sqldelight/',
     'android/core/src/main/kotlin/nz/myinspection/core/canon/',
     'android/core/src/test/kotlin/nz/myinspection/core/canon/',
     'android/core/src/main/kotlin/nz/myinspection/core/template/Template\.kt'
```

`stop.txt`:
```text
2026-12-14T12:04:48.6874563Z
tree=34072,32700,17136,28504,5508,13216,29736,3928,31308,33904,32680,33860,7260,14744,12576,6468,29516,3916,10992,9360,28520,28912,23636,23392,15708,33236,30476,13532,33032,12740,3480,22188,25140,17504,31836,31380,10952,11936,32028,34588,30252,3216,304,32608,10328,13496,5024,7976,31416,23732,15624,4620,29244,30028,33572,20372,28448,27856,25884,6576,31988,31516,24696,18784,27252,16416,30796,30204,29020,5576,13652,32988,16604,3888,17332,5704,7028,27036,4968,33532,25060,16004,31164,14024,7916,24660,22688,17468,23076,32332,29572,34496,21296,21096,25232,23652,29364,9520,8476
stopped=
kill_error=
left=
```

`config-restored.txt`:
```text
2026-12-14T12:04:49.1428761Z
sha256=1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da

```

`run.json`:
```text
{
  "cwd": "D:\\wt\\MyInspection\\T2-CAP2-SCHEMA-V7",
  "timeout_sec": 900,
  "started_utc": "2026-12-14T12:04:20.2369154Z",
  "tools": "Read,Edit,Write",
  "prompt": "Change three files under android/core/src/main/sqldelight/nz/myinspection/core/db/ and nothing else. Each text below is every line between its \"=== begin\" and \"=== end\" marker lines; the marker lines are not part of it. Copy each text byte for byte, with LF line ends.\n1. Use the Write tool once to create the new file android/core/src/main/sqldelight/nz/myinspection/core/db/6.sqm. Its whole content is this text of 11 lines, which ends with one LF:\n=== begin 6.sqm\n-- v6 -> v7 (plans/capture-2.md, wave 3): expand only; existing rows keep their meaning.\n-- A v6 photo names its item only through inspection_item_id, so item_stable_id stays NULL.\nALTER TABLE photo ADD COLUMN item_stable_id TEXT;\n\n-- A v6 inspection has no row and keeps the adverse-only rule it was created under.\nCREATE TABLE inspection_photo_policy (\n    inspection_id TEXT NOT NULL PRIMARY KEY,\n    photo_policy TEXT NOT NULL,\n    created_at INTEGER NOT NULL,\n    CHECK (photo_policy IN ('ADVERSE_ONLY', 'EVERY_RATED_ITEM'))\n);\n=== end 6.sqm\n2. Use the Write tool once to create the new file android/core/src/main/sqldelight/nz/myinspection/core/db/InspectionPhotoPolicy.sq. Its whole content is this text of 21 lines, which ends with one LF:\n=== begin InspectionPhotoPolicy.sq\n-- The item photo policy of one inspection, fixed when the inspection is created (plans/capture-2.md, wave 3).\n-- inspection_id reuses the inspection's UUID identity. The row is immutable, as a report import receipt is:\n-- no query updates or deletes it, so a changed default never changes an existing inspection.\n-- An inspection without a row was created before schema v7, under the adverse-only rule.\nCREATE TABLE inspection_photo_policy (\n    inspection_id TEXT NOT NULL PRIMARY KEY,\n    photo_policy TEXT NOT NULL,\n    created_at INTEGER NOT NULL,\n    CHECK (photo_policy IN ('ADVERSE_ONLY', 'EVERY_RATED_ITEM'))\n);\n\n-- Only for a DRAFT inspection; the primary key refuses a second row.\ninsert:\nINSERT INTO inspection_photo_policy (inspection_id, photo_policy, created_at)\nSELECT :inspection_id, :photo_policy, :created_at\nWHERE EXISTS (SELECT 1 FROM inspection WHERE id = :inspection_id AND status = 'DRAFT');\n\nselectByInspection:\nSELECT photo_policy\nFROM inspection_photo_policy\nWHERE inspection_id = :inspection_id;\n=== end InspectionPhotoPolicy.sq\n3. Use the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq. Directly after the line \"    deleted_at INTEGER,\" of CREATE TABLE photo, insert these 2 lines:\n=== begin Photo.sq\n    -- The stable id of the item that an item photo shows, also before the item has a rating; NULL for a room photo.\n    item_stable_id TEXT,\n=== end Photo.sq\nWrite no other file and run no command. If a hook refuses a Write or an Edit, stop and print the refusal text.\n",
  "targets": "android/core/src/main/sqldelight/nz/myinspection/core/db/6.sqm=new:4e9889b2e5b8717c0c3bae2727e0d8563a94cb87:11,android/core/src/main/sqldelight/nz/myinspection/core/db/InspectionPhotoPolicy.sq=new:742bdb7919722e33de91c303861c9bee95ca043f:21,android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq=7529649e3f06240173a00ca94ed75f6059c19803:a9ffc6cb6b06f72e2768a057970de60f4c81e5a7:2",
  "claude": "C:\\Users\\Admin\\.local\\bin\\claude.exe",
  "pid": 34072,
  "session_id": "81a18fda-1833-4bae-a320-ee82810b51bd"
}
```

`evidence.txt`:
```text
claude_exit=0
claude_code_version=2.1.346
init_cwd=D:\wt\MyInspection\T2-CAP2-SCHEMA-V7
init_session=81a18fda-1833-4bae-a320-ee82810b51bd
init_model=claude-sonnet-5-5
init_tools=Edit,Read,Write
tool_use Write id=toolu_019JWs3qR3Pqctidf2f52ZFy path=D:\wt\MyInspection\T2-CAP2-SCHEMA-V7\android\core\src\main\sqldelight\nz\myinspection\core\db\6.sqm
tool_use Write id=toolu_01PLCZrReD9DMpErEeD3TJvx path=D:\wt\MyInspection\T2-CAP2-SCHEMA-V7\android\core\src\main\sqldelight\nz\myinspection\core\db\InspectionPhotoPolicy.sq
tool_use Edit id=toolu_013BvrFUGf3mFY152hmDF4RZ path=D:\wt\MyInspection\T2-CAP2-SCHEMA-V7\android\core\src\main\sqldelight\nz\myinspection\core\db\Photo.sq
tool_result id=toolu_019JWs3qR3Pqctidf2f52ZFy error=
tool_result id=toolu_01PLCZrReD9DMpErEeD3TJvx error=
tool_result id=toolu_013BvrFUGf3mFY152hmDF4RZ error=
target android/core/src/main/sqldelight/nz/myinspection/core/db/6.sqm tool_uses=1 blob=4e9889b2e5b8717c0c3bae2727e0d8563a94cb87 expected=4e9889b2e5b8717c0c3bae2727e0d8563a94cb87 numstat=11 0 expected_numstat=11 0
target android/core/src/main/sqldelight/nz/myinspection/core/db/InspectionPhotoPolicy.sq tool_uses=1 blob=742bdb7919722e33de91c303861c9bee95ca043f expected=742bdb7919722e33de91c303861c9bee95ca043f numstat=21 0 expected_numstat=21 0
target android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq tool_uses=1 blob=a9ffc6cb6b06f72e2768a057970de60f4c81e5a7 expected=a9ffc6cb6b06f72e2768a057970de60f4c81e5a7 numstat=2 0 expected_numstat=2 0
frozen_strays=
hook hook_started PreToolUse:Write id=84685eaf-120e-45da-a69f-49edfcb13672 exit= outcome= output= at=12/14/2026 12:04:32
hook hook_started PreToolUse:Write id=11b3f791-9e1f-4021-8e8b-5c4c23df86ae exit= outcome= output= at=12/14/2026 12:04:32
hook hook_response PreToolUse:Write id=11b3f791-9e1f-4021-8e8b-5c4c23df86ae exit=0 outcome=success output= at=12/14/2026 12:04:33
hook hook_response PreToolUse:Write id=84685eaf-120e-45da-a69f-49edfcb13672 exit=0 outcome=success output= at=12/14/2026 12:04:33
hook hook_started PreToolUse:Write id=dfae0da1-6411-4678-9a16-b27b91ce554b exit= outcome= output= at=12/14/2026 12:04:35
hook hook_started PreToolUse:Write id=86780819-837c-4934-bcda-e9fc3ff8f768 exit= outcome= output= at=12/14/2026 12:04:35
hook hook_response PreToolUse:Write id=86780819-837c-4934-bcda-e9fc3ff8f768 exit=0 outcome=success output= at=12/14/2026 12:04:36
hook hook_response PreToolUse:Write id=dfae0da1-6411-4678-9a16-b27b91ce554b exit=0 outcome=success output= at=12/14/2026 12:04:36
hook hook_started PreToolUse:Edit id=6b0bd811-e81f-433a-ac81-60d740090617 exit= outcome= output= at=12/14/2026 12:04:38
hook hook_started PreToolUse:Edit id=6b6011b1-0245-4315-974f-0dd081820bbd exit= outcome= output= at=12/14/2026 12:04:38
hook hook_response PreToolUse:Edit id=6b6011b1-0245-4315-974f-0dd081820bbd exit=0 outcome=success output= at=12/14/2026 12:04:39
hook hook_response PreToolUse:Edit id=6b0bd811-e81f-433a-ac81-60d740090617 exit=0 outcome=success output= at=12/14/2026 12:04:39
guard_process pid=17332 name=pwsh.exe created=2026-12-14T12:04:39.0312210Z command="C:\Program Files\PowerShell\7\pwsh.exe" -NoProfile -ExecutionPolicy Bypass -File D:/wt/MyInspection/T2-CAP2-SCHEMA-V7/.claude/hooks/guard-frozen.ps1
guard_process pid=29516 name=pwsh.exe created=2026-12-14T12:04:35.6214720Z command="C:\Program Files\PowerShell\7\pwsh.exe" -NoProfile -ExecutionPolicy Bypass -File D:/wt/MyInspection/T2-CAP2-SCHEMA-V7/.claude/hooks/guard-frozen.ps1
guard_process pid=9520 name=pwsh.exe created=2026-12-14T12:04:32.7805780Z command="C:\Program Files\PowerShell\7\pwsh.exe" -NoProfile -ExecutionPolicy Bypass -File D:/wt/MyInspection/T2-CAP2-SCHEMA-V7/.claude/hooks/guard-frozen.ps1
```

## PR summary

### What
Schema v7: `photo.item_stable_id` and the table `inspection_photo_policy`, with the migration, its snapshot and a migration test.

### Why / Intent
Wave 3 of `plans/capture-2.md` stores the photo policy of each inspection and an item photo taken before a rating.

### How / Behaviour
Expand only. Every v6 row keeps its values. The new column is NULL and the new table is empty after the migration.

### System impact
No Kotlin caller changes. T2-CAP2-POLICY-STORE and T2-CAP2-ITEM-PHOTO-SQL use the new schema.

### Security
Not applicable: no new input from outside the app. The snapshot holds the schema only, with no rows.

### Tests and review
`SchemaV7Test` migrates a copy of `6.db` holding one photo and checks it, and checks the policy contract on a migrated and a fresh database. Eleven mutants each fail a named check, each run fresh.

### Risk
Medium: a schema version change. The migration verification and the snapshot gate check it.

### Ownership
Card T2-CAP2-SCHEMA-V7, plan `plans/capture-2.md`.

### Docs
T2-CAP2-POLICY-STORE adds the section "Schema v7" to `docs/DATABASE-DESIGN.md`.
