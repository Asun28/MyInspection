---
id: T2-CAP2-REPORT-LIST
title: PastInspections lists the finalized inspections of a property, newest first
status: merged
depends_on: []
parallelizable_with: [T2-CAP2-RULINGS, T2-CAP2-PHOTO-POLICY, T2-CAP2-STAGE-FORCE]
allow_paths:
  - android/core/src/main/sqldelight/nz/myinspection/core/db/Inspection.sq
  - android/core/src/main/kotlin/nz/myinspection/core/history/PastInspections.kt
  - android/core/src/test/kotlin/nz/myinspection/core/history/PastInspectionsTest.kt
  - scripts/_config.ps1
  - specs/tasks/T2-CAP2-REPORT-LIST.md
plan_ref: plans/capture-2.md
requirements:
  - R1. PastInspections.finalizedFor shall return one entry for each inspection of the property that is FINALIZED and not deleted, ordered by scheduled_at descending and then by id descending.
  - R2. PastInspections.finalizedFor shall return no entry for a DRAFT inspection, for a deleted inspection or for an inspection of another property.
  - R3. Each entry shall hold the id, the type, the scheduled_at and the finalized_at of its inspection row.
  - R4. PastInspections.finalizedFor shall return a list that a caller cannot change.
  - R5. The implementer shall remove only the FrozenPaths entry `android/core/src/main/sqldelight/` from scripts/_config.ps1 of the card worktree, only after the RED run, and only inside step 3 of section Frozen-path version review.
  - R6. WHEN step 3 ends, whether claude -p succeeds, fails or exceeds its deadline, and whether a log write or the process cleanup fails, step 3 shall write the recorded baseline bytes back to scripts/_config.ps1.
  - R7. The candidate shall pass the SQLDelight migration verification `:core:verifyMainMyInspectionDatabaseMigration` and the per-path schema snapshot gate `scripts/check-secrets.ps1`.
  - R8. The implementer shall write selectFinalizedByProperty to Inspection.sq only through the fresh headless claude -p process of step 3, started with the card worktree as its working directory.
  - R9. The working tree, the index and HEAD of the candidate shall each hold scripts/_config.ps1 as the recorded baseline, blob 46501396168eab5b79eb464a99e9ab88b7aab4fc.
forbid:
  - A change to an existing statement of Inspection.sq, or to a .sqm file or a database snapshot
  - A new .sqm file, a new database snapshot, or a table, column, index, trigger or row change
  - Disabling or bypassing guard-frozen, a change to another FrozenPaths entry, or a change to scripts/_config.ps1 outside the card worktree
  - A write to Inspection.sq by the AIDLC lane itself or by any process other than the claude -p process of step 3
non_goals:
  - "A screen, a view model or a caller in :app (wave 2 of plans/capture-2.md)"
  - "Item results or photos of a past inspection; the compare cards of wave 3 read them"
  - "Draft inspections; selectDraftByProperty already lists them"
acceptance:
  - "A1 [R1][R3] PastInspectionsTest on real SQLite - a property with a finalized ROUTINE at two times and a finalized EXIT between them gives three entries, newest scheduled_at first, each with the four values of its row (dod)."
  - "A2 [R1] Two finalized inspections with the same scheduled_at come in descending id order (dod)."
  - "A3 [R2] A DRAFT inspection, a finalized inspection whose deleted_at is set and a finalized inspection of another property are absent, and an unknown property id gives an empty list (dod)."
  - "A4 [R4] A cast of the result to MutableList and a call of add fail with UnsupportedOperationException (dod)."
  - "A5 RED first - on base the DoD exits 1 because no test matches PastInspectionsTest; the exit code and the Gradle message are in Attempt evidence."
  - "A6 [R7] On the candidate the Gradle call of the DoD runs :core:verifyMainMyInspectionDatabaseMigration after PastInspectionsTest and exits 0, and scripts/check-secrets.ps1 then prints check-secrets: PASS (dod)."
  - "A7 [R9] The last DoD step prints [DOD-PASS] only when the raw-byte SHA-256 of the working-tree file, the blob in git ls-files -s and git rev-parse HEAD:scripts/_config.ps1 all match the recorded baseline (dod)."
  - "A8 [R5][R6] Attempt evidence holds config-removed.txt, stop.txt and config-restored.txt of step 3: the diff of one deleted line, the entry; the process tree with nothing left; the baseline SHA-256 and an empty diff; each with its UTC time."
  - "A9 [R8] Attempt evidence holds run.json and evidence.txt of step 3: cwd, session id, child pid and prompt; the claude version; the one Edit tool use on the worktree Inspection.sq; PreToolUse:Edit hooks with exit 0 and no deny; a pwsh process of the worktree guard-frozen.ps1 path inside that hook window; Inspection.sq numstat 6 0."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.history.PastInspectionsTest" :core:verifyMainMyInspectionDatabaseMigration && pwsh -NoProfile -File scripts/check-secrets.ps1 && node -e "const cp=require('child_process'),fs=require('fs'),cr=require('crypto');const F='scripts/_config.ps1',B='46501396168eab5b79eb464a99e9ab88b7aab4fc',S='1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da';const sha=b=>cr.createHash('sha256').update(b).digest('hex');const git=a=>cp.execFileSync('git',a,{encoding:'utf8'}).trim();const fail=m=>{console.log('[DOD-FAIL] '+F+' '+m);process.exit(1)};if(sha(cp.execFileSync('git',['cat-file','blob',B]))!==S)fail('baseline blob has another SHA-256');if(sha(fs.readFileSync(F))!==S)fail('working tree bytes differ from the baseline');if(git(['ls-files','-s','--',F]).split(/\s+/)[1]!==B)fail('index differs from blob '+B);if(git(['rev-parse','HEAD:'+F])!==B)fail('HEAD differs from blob '+B);console.log('[DOD-PASS] '+F+' is blob '+B+' with SHA-256 '+S+' in the working tree, the index and HEAD')"
dod_exit: 0
dod_assert: PastInspectionsTest passes on real SQLite - finalizedFor returns the finalized, not deleted inspections of one property, newest first with ties by id, each with its id, type, scheduled_at and finalized_at, in a list that cannot be changed. In the same Gradle call verifyMainMyInspectionDatabaseMigration passes; then check-secrets passes, and scripts/_config.ps1 matches the recorded baseline blob and raw-byte SHA-256 in the working tree, the index and HEAD. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named check - drop the status filter (A3); drop the deleted_at filter (A3); drop the property filter (A3); order ascending (A1); order ties by id ascending (A2); return the mutable list (A4); leave the FrozenPaths entry removed (A7); stage a changed scripts/_config.ps1 under a baseline working tree (A7); a HEAD whose scripts/_config.ps1 differs (A7); the baseline with CRLF line ends (A7); a log write that fails after the removal (A8); a claude -p child past its deadline (A8); a Kill call that throws (A8)
doc_sync: TASK-BOARD row
---

# T2-CAP2-REPORT-LIST

## Deliverable
`PastInspections(db).finalizedFor(propertyId)` in `core/history/PastInspections.kt` returns the finalized inspections of a property, newest first.
New: the query `selectFinalizedByProperty` in `Inspection.sq`, the data class `PastInspection`, and `PastInspectionsTest`.
The run uses a query-only exception to the freeze of `android/core/src/main/sqldelight/`. Section "Frozen-path version review" records it.

## Why
Point U2 of `plans/capture-2.md` section 1, from the owner's words of 2026-12-12: the app lists the finalized inspections of a property by date.
`Inspection.sq` has `selectById`, `selectActive` and `selectDraftByProperty`, but no property-scoped finalized-inspection query. No card owns the dated list.

## Frozen-path version review
This card is the query-level version review of one query, `selectFinalizedByProperty` in `Inspection.sq`.

Ruling:
- Who and where: the owner, in orchestrator session aidlc-7a.
- When: 2026-12-12 (UTC).
- The owner's words: the AskUserQuestion answer "Grant query-only (Recommended)".
- What it grants: a freeze exception for one query of this card. The card and `plans/capture-2.md` record it. The frozen path is unfrozen for this run only and restored after it. The DoD adds the migration verification and the schema snapshot gate. Codex reviews this revision before the run.

Why the ruling is needed:
- `android/core/src/main/sqldelight/` is an entry of `FrozenPaths` in `scripts/_config.ps1` (line 63).
- `.claude/hooks/guard-frozen.ps1` refuses a write to a path that matches an entry.
- `docs/DELIVERY-LOG.md` lines 330 to 334 require a version review for a new table, column or query. The change must also pass `verifyMigrations` and the per-path schema snapshot gate.

The approval covers this query and nothing else:

```sql
selectFinalizedByProperty:
SELECT id, type, scheduled_at, finalized_at
FROM inspection
WHERE property_id = :property_id AND status = 'FINALIZED' AND deleted_at IS NULL
ORDER BY scheduled_at DESC, id DESC;
```

- The query goes after `selectDraftByProperty`. No existing statement changes.
- No table, column, index, trigger or row changes. The schema version does not change.
- No `.sqm` file is added, and no empty `.sqm` is made. No file under `android/core/src/main/sqldelight/databases/` changes.
- If the work shows that a DDL change is necessary, the run stops and the implementer asks the owner. A full migration proposal then goes in a new card.

Baseline of `scripts/_config.ps1`, recorded on base commit fafb94eade4e385445c7a526559099381d9edb4c:
- Blob: 46501396168eab5b79eb464a99e9ab88b7aab4fc.
- SHA-256 of the raw bytes: 1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da (77438 bytes, UTF-8 with BOM, LF; `.gitattributes` sets `eol=lf`).
- If `origin/master` holds another blob of this file when the run starts or at a base sync, the implementer stops. The owner then amends the baseline with `aidlc card amend`.

Why step 3 is a separate process:
- The lanes are subagents of a Claude Code session whose project directory is `D:/Projects/AIDLC`. Its `.claude/settings.json` does not wire guard-frozen.
- A fresh `claude -p` process started in the card worktree loads the worktree's unchanged `.claude/settings.json`. Its guard-frozen then reads the worktree's `scripts/_config.ps1`.
- guard-frozen is never disabled or bypassed. `.claude/settings.json` and the hook do not change.

The run follows these steps:
1. The implementer records the RED run on base with the entry in place.
2. The implementer saves the script below to a file outside the worktree. This card uses LF line ends. The file is the text between the line ```` ```powershell ```` and the closing fence, byte for byte: UTF-8 without BOM, LF line ends, one final LF.
3. The implementer runs `pwsh -NoProfile -File <script> -Worktree <card worktree> -LogDir <directory outside the worktree>`. The script works in this order:
   - It checks the baseline and the entry. These checks change nothing.
   - Inside `try`, it removes the entry, writes every log, and starts `claude -p` as a child process in the worktree with a deadline of `-TimeoutSec` (default 900).
   - Past the deadline it fails with `[STEP3-TIMEOUT]`. After the child exits, it waits for the output to close until the deadline, at least 10 s, and fails with `[STEP3-DRAIN]` otherwise.
   - While the child runs, it opens a `Process` object for each new descendant in a process snapshot. It keeps the object only if its start time equals the snapshot's creation time to the microsecond.
   - It keeps the handle of each held object open, so Windows cannot reuse that pid. It never looks a recorded pid up again.
   - In `finally`, it calls `Kill($true)` on a child that still runs, then `Kill()` on each held object that still runs. It waits on those objects at most 30 s.
   - It fails with `[STEP3-KILL]` if `Kill` threw or a held process still runs. `stop.txt` records the held tree, the stopped pids and the survivors.
   - An inner `finally` then writes the baseline bytes back and checks their SHA-256. It runs on every exit path, also when a log write or the process cleanup fails. An outer `finally` disposes the held objects.
   - It then checks the stream-json events of this session id. It also checks the guard-frozen process that it saw while the child ran. Any failed check exits 1 with a `[STEP3-...]` code.
4. The implementer copies `config-removed.txt`, `stop.txt`, `config-restored.txt`, `run.json` and `evidence.txt` into Attempt evidence. `stream-<session id>.jsonl` and `claude-debug-<session id>.log` stay in the log directory as records.
5. The implementer writes the Kotlin files and runs the DoD. The lane never writes `Inspection.sq`; if step 3 fails, the implementer reports and stops.

```powershell
param([Parameter(Mandatory)][string]$Worktree, [Parameter(Mandatory)][string]$LogDir, [int]$TimeoutSec = 900)
$ErrorActionPreference = 'Stop'
$baseBlob = '46501396168eab5b79eb464a99e9ab88b7aab4fc'
$baseSha = '1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da'
$entry = "    'android/core/src/main/sqldelight/',`n"
$sq = 'android/core/src/main/sqldelight/nz/myinspection/core/db/Inspection.sq'
$Worktree = (Resolve-Path -LiteralPath $Worktree).Path
$cfg = Join-Path $Worktree 'scripts/_config.ps1'
$hookPath = (Join-Path $Worktree '.claude/hooks/guard-frozen.ps1').Replace('\', '/')
$sqPath = (Join-Path $Worktree $sq).Replace('\', '/')
$sid = [guid]::NewGuid().ToString()
$prompt = @'
Use the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/Inspection.sq.
Directly after the line "ORDER BY scheduled_at ASC, id ASC;" that ends selectDraftByProperty, insert one empty line and then these five lines:
selectFinalizedByProperty:
SELECT id, type, scheduled_at, finalized_at
FROM inspection
WHERE property_id = :property_id AND status = 'FINALIZED' AND deleted_at IS NULL
ORDER BY scheduled_at DESC, id DESC;
Change nothing else and write no other file. If a hook refuses the Edit, stop and print the refusal text.
'@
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
$claude = (Get-Command claude -CommandType Application).Source
$streamFile = Join-Path $LogDir "stream-$sid.jsonl"
$debugFile = Join-Path $LogDir "claude-debug-$sid.log"

$rc = $null; $child = $null; $childMade = $null; $held = @{}; $guards = @{}
try {
  New-Item -ItemType Directory -Force $LogDir | Out-Null
  if ((Test-Path -LiteralPath $streamFile) -or (Test-Path -LiteralPath $debugFile)) { throw '[STEP3-LOG] the log files of this session id already exist' }
  [IO.File]::WriteAllBytes($cfg, [Text.Encoding]::UTF8.GetBytes($text.Replace($entry, '')))
  Write-Log 'config-removed.txt' ((Get-Utc) + "`n" + ((git -C $Worktree diff -- scripts/_config.ps1) -join "`n"))
  $psi = [Diagnostics.ProcessStartInfo]::new($claude)
  foreach ($a in @('-p', $prompt, '--session-id', $sid, '--model', 'sonnet', '--tools', 'Read,Edit', '--strict-mcp-config', '--permission-mode', 'acceptEdits', '--output-format', 'stream-json', '--verbose', '--include-hook-events', '--debug-file', $debugFile)) { $psi.ArgumentList.Add($a) }
  $psi.WorkingDirectory = $Worktree; $psi.UseShellExecute = $false; $psi.RedirectStandardOutput = $true; $psi.RedirectStandardError = $true
  foreach ($k in @($psi.Environment.Keys)) { if ($k -match '^(CLAUDE_CODE_|CLAUDECODE$|CLAUDE_PID$|CLAUDE_PROJECT_DIR$)') { [void]$psi.Environment.Remove($k) } }
  $deadline = [DateTime]::UtcNow.AddSeconds($TimeoutSec)
  $child = [Diagnostics.Process]::Start($psi); $childMade = $child.StartTime
  $out = $child.StandardOutput.ReadToEndAsync(); $err = $child.StandardError.ReadToEndAsync()
  Write-Log 'run.json' (@{ cwd = $Worktree; session_id = $sid; pid = $child.Id; claude = $claude; prompt = $prompt; timeout_sec = $TimeoutSec; started_utc = (Get-Utc) } | ConvertTo-Json)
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
$uses = @($ev | Where-Object { $_.type -eq 'assistant' } | ForEach-Object { $_.message.content } | Where-Object { $_.type -eq 'tool_use' -and $_.name -eq 'Edit' })
$results = @($ev | Where-Object { $_.type -eq 'user' } | ForEach-Object { $_.message.content } | Where-Object { $_.type -eq 'tool_result' -and $uses.Count -eq 1 -and $_.tool_use_id -eq $uses[0].id })
$hooks = @($ev | Where-Object { $_.type -eq 'system' -and $_.subtype -in 'hook_started', 'hook_response' -and $_.hook_name -eq 'PreToolUse:Edit' })
$started = @($hooks | Where-Object subtype -eq 'hook_started' | ForEach-Object { ConvertTo-Utc $_.written_at })
$ended = @($hooks | Where-Object subtype -eq 'hook_response' | ForEach-Object { ConvertTo-Utc $_.written_at })
$g = @($guards.Values | Where-Object name -eq 'pwsh.exe')
$numstat = (git -C $Worktree diff --numstat -- $sq) -join ''
Write-Log 'evidence.txt' ((@("claude_exit=$rc", "claude_code_version=$($init.claude_code_version)", "init_cwd=$($init.cwd)", "init_session=$($init.session_id)", "init_model=$($init.model)", "edit_tool_use=$($uses.id) $($uses.input.file_path)", "edit_result_error=$($results.is_error)", "inspection_sq_numstat=$numstat") + @($hooks | ForEach-Object { "hook $($_.subtype) $($_.hook_name) id=$($_.hook_id) exit=$($_.exit_code) outcome=$($_.outcome) output=$($_.output) at=$($_.written_at)" }) + @($g | ForEach-Object { "guard_process pid=$($_.pid) name=$($_.name) created=$($_.created_utc.ToString('o')) command=$($_.command)" })) -join "`n")
if ($rc -ne 0 -or (Get-Norm $init.cwd) -ne (Get-Norm $Worktree) -or $init.session_id -ne $sid) { throw '[STEP3-RUN] claude -p did not run as recorded in the worktree' }
if ($uses.Count -ne 1 -or (Get-Norm $uses[0].input.file_path) -ne (Get-Norm $sqPath) -or $results.Count -ne 1 -or $results[0].is_error) { throw '[STEP3-EDIT] not exactly one successful Edit of the worktree Inspection.sq' }
if ($started.Count -lt 1 -or $ended.Count -ne $started.Count -or @($hooks | Where-Object { $_.subtype -eq 'hook_response' -and ($_.exit_code -ne 0 -or "$($_.output)" -match 'deny') }).Count -gt 0) { throw '[STEP3-HOOK] the PreToolUse:Edit hooks did not all run and allow' }
$lo = ($started | Measure-Object -Minimum).Minimum.AddSeconds(-2); $hi = ($ended | Measure-Object -Maximum).Maximum.AddSeconds(2)
if ($g.Count -lt 1 -or @($g | Where-Object { (Get-Norm $_.command) -notlike "*$(Get-Norm $hookPath)*" -or $_.created_utc -lt $lo -or $_.created_utc -gt $hi }).Count -gt 0) { throw '[STEP3-HOOK] no guard-frozen process from the worktree hook path inside the Edit hook window' }
if ($numstat -notmatch '^6\s+0\s') { throw "[STEP3-DIFF] Inspection.sq numstat is '$numstat', not 6 added and 0 deleted" }
Get-Content -LiteralPath (Join-Path $LogDir 'evidence.txt')
```

## Design notes
- Query: the rows with `property_id = :property_id`, `status = 'FINALIZED'` and `deleted_at IS NULL`, ordered by `scheduled_at DESC, id DESC`. The index `idx_inspection_property` serves it.
- `PastInspection(inspectionId: String, type: String, scheduledAt: Long, finalizedAt: Long)`. The table CHECK gives every FINALIZED row a `finalized_at`.
- The result is wrapped in `Collections.unmodifiableList`: `toList()` of two or more items returns a `java.util.ArrayList`.
- The new query adds no table, column or index, so no migration and no snapshot changes.
- The test opens an in-memory database (`JdbcSqliteDriver.IN_MEMORY`, `MyInspectionDatabase.Schema.create`) and inserts inspection rows through `inspectionQueries.insert`, which takes the status, `finalized_at` and `data_hash`. No query sets `deleted_at`; the test sets it with one SQL statement through the driver.

## Size estimate
A sketch on fafb94ea changes 114 lines, all added: 6 in `Inspection.sq`, 22 in `PastInspections.kt` and 86 in the new test.
`scripts/_config.ps1` ends byte-identical to base and counts 0. The card file does not count.
The budget of 150 is at least 1.25 times that count (143). The registered sketch on 45134bdf changed 118 lines.
On the sketch the DoD exits 0 with 4 tests: 130 s for the first run, 86 s for the rerun with this revision. The migration verification, check-secrets and the baseline check pass.
On base it exits 1 in 92 s with `No tests found for given includes`. The Gradle step is the same in both revisions. All runs had a warm Gradle cache; check-secrets alone took 26 s.
Mutants of the sketch:
- An extra index on `inspection.status` makes `verifyMainMyInspectionDatabaseMigration` fail with `Error migrating from 1.db` and `idx_mutant_status - ADDED`.
- The last DoD step prints `[DOD-FAIL]` and exits 1 in four cases: the entry left removed in the working tree; CRLF line ends; a staged copy without the entry under a baseline working tree; a HEAD (4de391ee~1) that holds another blob.

Step 3 trials in the sketch clone used `claude` 2.1.346 and the model claude-sonnet-5-5:
- With the entry in place, the clone's guard-frozen ran on PreToolUse:Edit and returned `permissionDecision: deny`. `Inspection.sq` did not change. This early trial used the same prompt through a direct call.
- Normal run of the script above, session 84d32e3f-edd1-4dc3-aff2-d0d39ad38ce7: exit 0. Evidence shows one Edit tool use on the clone's `Inspection.sq` and two PreToolUse:Edit hooks with exit 0 and no output. It also shows pwsh process 26360 running `-File D:/k/T2-REPORT-LIST/clone/.claude/hooks/guard-frozen.ps1` inside that hook window. The Edit wrote the six lines, byte-identical to the sketch. The baseline was written back.
- Log-failure run: a directory named `config-removed.txt` in the log directory made the first log write fail after the removal. `config-restored.txt` records the baseline SHA-256, and `scripts/_config.ps1` equals the baseline.
- Timeout run with `-TimeoutSec 5`: the script failed with `[STEP3-TIMEOUT]`. It held 9 processes of the tree, and `Kill($true)` ended all of them. It wrote the baseline back, and no process of that pid or session id remained.
- Kill-failure run: a copy of the script whose `Kill($true)` call throws, with `-TimeoutSec 5`. `Kill()` on the held objects ended 17 of 30 held processes; the others had already ended. The script failed with `[STEP3-KILL] Kill of process ... failed`. It wrote the baseline back, and no process remained.
- The normal run held 113 processes and stopped none: nothing of its tree ran after the child exited.
- A unit probe, `D:/k/T2-REPORT-LIST/probe-held.ps1`, loads the functions of the script from its text and passes 9 checks. `Get-Held` rejects a start time 1 microsecond off. It also rejects a new process under the record of an exited process.
- In the probe, a held process exits and a new process starts after it. `Stop-ChildTree` ends the child, and the new process still runs.
- The exact start-time rule matched all 387 processes of the session whose start time can be read. The script never holds, and so never kills, a process whose start time it cannot read.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, every test of `PastInspectionsTest` passes and `verifyMainMyInspectionDatabaseMigration` passes. Then `scripts/check-secrets.ps1` passes, and the last step prints `[DOD-PASS]` for `scripts/_config.ps1` in the working tree, the index and HEAD.

## PR summary
### What
`PastInspections(db).finalizedFor(propertyId)` lists the finalized inspections of one property, newest first.
The change adds the query `selectFinalizedByProperty` to `Inspection.sq`, the class `PastInspections` and its test.

### Why / Intent
Point U2 of `plans/capture-2.md`: the app lists the finalized inspections of a property by date.
No existing query or card gave this list.

### How / Behaviour
The query selects rows of the property with status FINALIZED and no `deleted_at`.
It orders them by `scheduled_at` descending, then by id descending.
The class maps each row to `PastInspection` and returns a list that a caller cannot change.

### System impact
The change adds one read-only query. No table, column, index, migration or database snapshot changes.
No caller in `:app` uses the class yet.

### Security
The query binds the property id as a parameter. It reads no personal data beyond the inspection row fields.

### Tests and review
`PastInspectionsTest` runs on in-memory SQLite and covers order, ties, filters and the read-only list.
The DoD also runs the migration verification, `check-secrets` and the `_config.ps1` baseline check. R3 reviews the candidate.

### Risk
Low. The owner granted a query-only freeze exception for `android/core/src/main/sqldelight/`.
A separate `claude -p` process wrote the query under the worktree guard-frozen hook, and `_config.ps1` is the baseline again.

### Ownership
The `:core` history package owns `PastInspections`. The capture-2 plan owns the callers of wave 2.

### Docs
The card records the freeze exception and the step-3 evidence. No other document changes.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `finalizedInspectionsComeNewestFirstWithTheirRowValues`: three finalized rows give `i-3`, `i-2`, `i-1` with their type, scheduled_at and finalized_at | pass |
| A2 | `sameScheduledAtComesInDescendingIdOrder`: two rows at 5000 give `i-b`, `i-a` | pass |
| A3 | `draftsDeletedRowsAndOtherPropertiesAreAbsent`: only `kept` is returned; an unknown property id gives an empty list | pass |
| A4 | `theResultCannotBeChanged`: the cast to `MutableList` and `add` throw `UnsupportedOperationException` | pass |
| A5 | RED on base 5924c798, entry in place: DoD exit 1, `Execution failed for task ':core:test'. > No tests found for given includes: [nz.myinspection.core.history.PastInspectionsTest](--tests filter)`. Behavioural RED on 8ff3682a, the new test against a stub `finalizedFor` that returns `emptyList()`: DoD exit 1, `4 tests completed, 4 failed`; A1 to A3 fail on `expected ... but found [[]]`, A4 fails on `Expected an exception of class java.lang.UnsupportedOperationException to be thrown, but was java.lang.ClassCastException` | pass |
| A6 | DoD exit 0: `TEST-nz.myinspection.core.history.PastInspectionsTest.xml` reports `tests="4" skipped="0" failures="0" errors="0"`; the same Gradle call ran `:core:verifyMainMyInspectionDatabaseMigration`; then `check-secrets: PASS` | pass |
| A7 | The DoD prints `[DOD-PASS] scripts/_config.ps1 is blob 46501396168eab5b79eb464a99e9ab88b7aab4fc with SHA-256 1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da in the working tree, the index and HEAD` | pass |
| A8 | Step 3 exit 0. `config-removed.txt` holds the diff of one deleted line, the entry; `stop.txt` holds the tree with `stopped=` and `left=` empty; `config-restored.txt` holds the baseline SHA-256 and an empty diff. Each starts with its UTC time. Copies below | pass |
| A9 | `run.json` and `evidence.txt` below: cwd `D:\wt\MyInspection\T2-CAP2-REPORT-LIST`, session 5febba82-bda5-4068-b0a0-1662117441a9, child pid 44004, claude 2.1.346, one Edit `toolu_019MbsjmzgQr6aKUznBo1CRe` on the worktree `Inspection.sq`, two PreToolUse:Edit hooks with exit 0 and no output, pwsh 21020 running the worktree `guard-frozen.ps1` at 09:56:29.80Z inside the hook window, numstat `6 0` | pass |
| Size | 114 added lines, 0 deleted, outside this card file: `PastInspections.kt` 22, `Inspection.sq` 6, `PastInspectionsTest.kt` 86. `scripts/_config.ps1` is byte-identical to base. Budget 150 | pass |
| Hygiene | Each mutant replaced `PastInspections.kt` alone, ran `PastInspectionsTest` and was restored; the restored file was compared byte for byte. The lane writes no `Inspection.sq`, so the filter mutants read `selectActive` and filter in Kotlin. Drop the property filter: A3 test fails. Drop the status filter: A3 test fails. Order ascending: A1 and A2 tests fail. Ties by id ascending: A2 test fails. Return the mutable list: A4 test fails. Not run in this run: drop the deleted_at filter (no existing query lacks the `deleted_at IS NULL` filter, and a query mutant needs a write to `Inspection.sq`); the four A7 mutants and the three A8 mutants (each changes `scripts/_config.ps1`, which R5 and the forbid lines allow only inside step 3). Section Size estimate records their runs on the sketch clone before the run | partial |
| Guards | The change adds one guard: `checkNotNull(row.finalized_at)`. Loosened form `row.finalized_at ?: 0`: equivalent, the table CHECK gives every FINALIZED row a `finalized_at`, so no row the query returns can tell them apart | pass |

Step 3 evidence files, copied from the log directory `D:/k/T2-REPORT-LIST/lane/step3-log` (the stream and debug logs stay there):

```text
== config-removed.txt
2026-12-12T09:55:53.8528714Z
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

== stop.txt
2026-12-12T09:56:47.7939905Z
tree=44004,23304,27376,1172,41752,19096,27172,32096,26776,37332,18692,29920,39176,29724,29576,25572,2128,21332,34040,42704,30292,37128,5664,6844,17284,42692,38160,21020,14124,32464,42096,15696,42288,25148,5036,5232,35980,12732,39720,3268,27104,30888,21584,39904,20400,5820,26504,35564,8376,27088,35300,25900,25308,28724,24124,33972,30620,30028,30684,40300,7624,31200,28032,14392,34344,29416,14440,9120,7936,24480,4868,24672,23684,41412,6148,30772,7328,7720,16580,22484,39616,37448,19364,5136,42540,34684,22272,35928,26604,19904,24040,30540,13792,13200,33884
stopped=
kill_error=
left=

== config-restored.txt
2026-12-12T09:56:50.1955754Z
sha256=1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da


== run.json
{
  "pid": 44004,
  "started_utc": "2026-12-12T09:55:54.3392844Z",
  "claude": "C:\\Users\\Admin\\.local\\bin\\claude.exe",
  "prompt": "Use the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/Inspection.sq.\nDirectly after the line \"ORDER BY scheduled_at ASC, id ASC;\" that ends selectDraftByProperty, insert one empty line and then these five lines:\nselectFinalizedByProperty:\nSELECT id, type, scheduled_at, finalized_at\nFROM inspection\nWHERE property_id = :property_id AND status = 'FINALIZED' AND deleted_at IS NULL\nORDER BY scheduled_at DESC, id DESC;\nChange nothing else and write no other file. If a hook refuses the Edit, stop and print the refusal text.",
  "timeout_sec": 900,
  "session_id": "5febba82-bda5-4068-b0a0-1662117441a9",
  "cwd": "D:\\wt\\MyInspection\\T2-CAP2-REPORT-LIST"
}

== evidence.txt
claude_exit=0
claude_code_version=2.1.346
init_cwd=D:\wt\MyInspection\T2-CAP2-REPORT-LIST
init_session=5febba82-bda5-4068-b0a0-1662117441a9
init_model=claude-sonnet-5-5
edit_tool_use=toolu_019MbsjmzgQr6aKUznBo1CRe D:\wt\MyInspection\T2-CAP2-REPORT-LIST\android\core\src\main\sqldelight\nz\myinspection\core\db\Inspection.sq
edit_result_error=
inspection_sq_numstat=6	0	android/core/src/main/sqldelight/nz/myinspection/core/db/Inspection.sq
hook hook_started PreToolUse:Edit id=b3c0442a-e916-4adf-8bda-51730f828a52 exit= outcome= output= at=12/12/2026 09:56:29
hook hook_started PreToolUse:Edit id=97d5741b-e7da-4601-b23c-be73943efdd6 exit= outcome= output= at=12/12/2026 09:56:29
hook hook_response PreToolUse:Edit id=97d5741b-e7da-4601-b23c-be73943efdd6 exit=0 outcome=success output= at=12/12/2026 09:56:30
hook hook_response PreToolUse:Edit id=b3c0442a-e916-4adf-8bda-51730f828a52 exit=0 outcome=success output= at=12/12/2026 09:56:31
guard_process pid=21020 name=pwsh.exe created=2026-12-12T09:56:29.8035980Z command="C:\Program Files\PowerShell\7\pwsh.exe" -NoProfile -ExecutionPolicy Bypass -File D:/wt/MyInspection/T2-CAP2-REPORT-LIST/.claude/hooks/guard-frozen.ps1

```
