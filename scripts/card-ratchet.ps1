#requires -Version 7
<#
.SYNOPSIS
  Card debt ratchet (issue #603): blocks a candidate that adds task-card findings that its trusted base does not have.
.DESCRIPTION
  -AidlcEntry <aidlc checkout>/bin/aidlc.js -Base <ref> [-RepoPath <checkout>]. The candidate is the HEAD commit of the
  checkout; the working tree is not read. The base is `git merge-base <Base> HEAD`, so a base branch that moved on gives
  its fork point. The caller names -Base, and the ratchet makes no fetch or other network call.
  One configuration: `git archive` copies specs/tasks and specs/archive/tasks of each side in turn into one temporary
  repository that holds the base's aidlc.config.json, and the one -AidlcEntry runs `cards validate --worktree` there
  (Get-CensusValidation of card-census.ps1). A candidate that changes cardsDir, archiveDir, plansDir, codePaths or
  tierPaths in aidlc.config.json fails closed.
  The changed cards are the .md files, _ files left out, that `git diff --name-only --no-renames` lists under the two
  directories. A changed card is active when the candidate has it in specs/tasks, not merged and without superseded_by;
  prose retirement and open dependencies keep it active. A line is a blocking finding or registry error of aidlc. It
  belongs to a card when it names the card's file name or the id that the candidate's file declares.
  Raw reading: a changed card that the candidate has and that is not active (archived, merged or superseded) is read raw
  on both sides. Its file moves into specs/tasks, and in its front matter only, `status: merged` reads as todo and the
  superseded_by line is removed, with optional spaces or tabs before the colon. Only lines of the raw-read cards count.
  Lines compare as case-sensitive multisets. Output:
  [RATCHET-BASE] the base and head commits, the entry and its version.
  [RATCHET-CHANGED] a line of the candidate that belongs to an active changed card.
  [RATCHET-HISTORICAL] each other line of the candidate while the base has an unused copy of it; [RATCHET-NEW] otherwise.
  [RATCHET-RAW] a raw line of the candidate that the raw lines of the base lack.
  [RATCHET-BLOCK] and exit 1 after a CHANGED, NEW or RAW line; [RATCHET-PASS] and exit 0 otherwise.
  [RATCHET-FAIL] and exit 2: a changed validator key, no merge base, a failed git archive or a fail-closed census answer.
  -SelfCheck [-Case <regex>] runs the cases (those whose names match) on a temporary fixture repository with the real
  -AidlcEntry and prints [RATCHET-SELF-CHECK-PASS] <n> cases.
#>
[CmdletBinding()]
param([string]$AidlcEntry, [string]$Base, [string]$RepoPath = (Get-Location).Path, [switch]$SelfCheck, [string]$Case = '')
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'; $ProgressPreference = 'SilentlyContinue'
$opt = @{ Entry = $AidlcEntry; Base = $Base; Repo = $RepoPath; Self = [bool]$SelfCheck; Case = $Case }   # the census binds the same names
. (Join-Path $PSScriptRoot 'card-census.ps1') -AsLibrary   # Get-CensusValidation, Get-CensusCards, Get-FrontMatter, Get-Scalar
function Invoke-CardRatchet([string]$Entry, [string]$Repo, [string]$BaseRef) {
  $b = "$(& git -C $Repo merge-base $BaseRef HEAD 2>$null)"; if ($LASTEXITCODE -or -not $b) { throw "[RATCHET-FAIL] -Base $BaseRef and HEAD have no merge base" }
  $hd = "$(& git -C $Repo rev-parse HEAD)"; $cfg = @(foreach ($c in $b, $hd) { (& git -C $Repo show "${c}:aidlc.config.json" 2>$null) -join "`n" })
  $j = @($cfg | ForEach-Object { $_ | ConvertFrom-Json -AsHashtable })
  $keys = @('cardsDir', 'archiveDir', 'plansDir', 'codePaths', 'tierPaths' | Where-Object { (ConvertTo-Json -InputObject $j[0][$_] -Compress -Depth 9) -cne (ConvertTo-Json -InputObject $j[1][$_] -Compress -Depth 9) })
  if ($keys) { throw "[RATCHET-FAIL] the candidate changes $($keys -join ', ') in aidlc.config.json" }
  $paths = @(& git -C $Repo -c core.quotepath=false diff --name-only --no-renames $b $hd -- specs/tasks specs/archive/tasks | Where-Object { $_ -match '^specs/(archive/)?tasks/[^/_][^/]*\.md$' })
  $t = Join-Path ([IO.Path]::GetTempPath()) "card-ratchet-$PID"; $tasks = Join-Path $t 'specs/tasks'; $act = @(); $rawIds = @(); $raw = @()
  $owner = { param($l) if ($l -match '^(.+?)(?:\.md)?: ') { $Matches[1] } }
  $side = { param($Sha, $Label) Remove-Item -LiteralPath (Join-Path $t 'specs') -Recurse -Force -ErrorAction SilentlyContinue; $z = Join-Path $t 'side.zip'
    & git -C $Repo archive --format=zip -o $z $Sha specs/tasks specs/archive/tasks 2>$null; if ($LASTEXITCODE) { throw "[RATCHET-FAIL] git archive of the $Label failed" }
    Expand-Archive -LiteralPath $z -DestinationPath $t -Force; $v = Get-CensusValidation $Entry $t; @(@($v['blocking']) + @($v['errors']) | ForEach-Object { "$_" }) }
  $rawRun = { if (-not $raw) { return }   # raw reading: into specs/tasks, status merged reads as todo, no superseded_by line
    foreach ($p in $raw) { $n = [IO.Path]::GetFileNameWithoutExtension($p)
      $src = @((Join-Path $t $p), (Join-Path $tasks "$n.md"), (Join-Path $t "specs/archive/tasks/$n.md") | Where-Object { Test-Path -LiteralPath $_ })
      if ($src) { $x = Get-Content -Raw -LiteralPath $src[0]; $fm = [regex]::Match($x, '(?s)\A\uFEFF?---\r?\n.*?\r?\n---[ \t]*(?:\r?\n|\z)').Value; Remove-Item -LiteralPath $src[0]
        Set-Content -NoNewline -LiteralPath (Join-Path $tasks "$n.md") -Value (($fm -replace '(?m)^(status[ \t]*:[ \t]*)merged\b', '${1}todo' -replace '(?m)^superseded_by[ \t]*:.*\r?\n', '') + $x.Substring($fm.Length)) } }
    $v = Get-CensusValidation $Entry $t; @(@($v['blocking']) + @($v['errors']) | ForEach-Object { "$_" } | Where-Object { (& $owner $_) -cin $rawIds }) }
  try {
    $null = New-Item -ItemType Directory -Force $t; & git init -q $t; Set-Content -LiteralPath (Join-Path $t 'aidlc.config.json') -Value $cfg[0]
    $lc = @(& $side $hd 'candidate'); $live = @(Get-CensusCards $tasks | Where-Object { $_.Status -ne 'merged' -and -not $_.By } | ForEach-Object { $_.Id })
    foreach ($p in $paths) { $n = [IO.Path]::GetFileNameWithoutExtension($p); $f = Join-Path $t $p
      $ids = @($n) + @($(if (Test-Path -LiteralPath $f) { Get-UncommentedValue (Get-Scalar "$(Get-FrontMatter (Get-Content -Raw -LiteralPath $f))" 'id') }) | Where-Object { $_ })
      if ($n -cin $live) { $act += $ids } elseif (Test-Path -LiteralPath $f) { $raw += $p; $rawIds += $ids } }
    $rc = @(& $rawRun); $lb = [Collections.Generic.List[string]]::new([string[]]@(& $side $b 'base')); $rb = [Collections.Generic.List[string]]::new([string[]]@(& $rawRun))
  } finally { Remove-Item -LiteralPath $t -Recurse -Force -ErrorAction SilentlyContinue }
  $out = @(foreach ($l in $lc) { if ((& $owner $l) -cin $act) { "[RATCHET-CHANGED] $l" } elseif ($lb.Remove($l)) { "[RATCHET-HISTORICAL] $l" } else { "[RATCHET-NEW] $l" } }) +
    @($rc | Where-Object { -not $rb.Remove($_) } | ForEach-Object { "[RATCHET-RAW] $_" })
  "[RATCHET-BASE] base=$b head=$hd entry=$Entry version=$((& node $Entry --version 2>$null) -join ' ')"; $out
  $n = @($out | Where-Object { $_ -notlike '[[]RATCHET-HISTORICAL]*' }).Count
  "[RATCHET-$(if ($n) { 'BLOCK' } else { 'PASS' })] changed=$($paths.Count) lines=$($lc.Count) historical=$($out.Count - $n) blocking=$n"
}
if (-not $opt.Self) {
  try { $o = @(Invoke-CardRatchet $opt.Entry (Resolve-Path -LiteralPath $opt.Repo).Path $opt.Base); $o; exit $(if ($o[-1] -like '[[]RATCHET-BLOCK]*') { 1 } else { 0 }) }
  catch { $m = "$($_.Exception.Message)"; if (-not $m.StartsWith('[RATCHET-FAIL]')) { $m = "[RATCHET-FAIL] $m" }; $m; exit 2 }
}
# Self-check: a fixture base with T9-OK (clean), T9-DONE (merged, with history), T9-ARCH (archived) and T9-OLD (prose-retired, with
# history and an open dependency); the commit `ahead` repairs T9-OLD. Each case commits one change on the base and runs the ratchet.
$fx = Join-Path ([IO.Path]::GetTempPath()) "card-ratchet-fixture-$PID"; $script:failed = @(); $script:cases = 0
try {
  $g = { $null = & git -C $fx -c user.name=x -c user.email=x@x -c commit.gpgsign=false -c core.autocrlf=false @args 2>&1 }
  $put = { param($Path, $Text) Set-Content -NoNewline -LiteralPath (Join-Path $fx $Path) -Value $Text }
  $edit = { param($Path, $From, $To) & $put $Path ((Get-Content -Raw -LiteralPath (Join-Path $fx $Path)) -creplace $From, $To) }
  $card = { param($Id, $More = '', $Head = "title: x`nstatus: todo`n") "---`nid: $Id`n$($Head)dod_command: pwsh -NoProfile -File scripts/x.ps1`nallow_paths:`n  - scripts/x.ps1`n$More---`n" }
  $bad = "---`nid: T9-BAD`ntitle: x`nstatus: todo`nallow_paths:`n  - scripts/x.ps1`n---`n"; $plan = "`nplan_ref: docs/x.md"
  $null = New-Item -ItemType Directory -Force (Join-Path $fx 'specs/tasks'), (Join-Path $fx 'specs/archive/tasks'); & $g init -q
  & $put 'aidlc.config.json' '{"schemaVersion":1,"cardsDir":"specs/tasks","archiveDir":"specs/archive/tasks","plansDir":"plans","maxWorkers":2}'
  & $put 'specs/tasks/T9-OK.md' (& $card 'T9-OK'); & $put 'specs/archive/tasks/T9-ARCH.md' (& $card 'T9-ARCH' '' "title: x`nstatus: merged`n")
  & $put 'specs/tasks/T9-DONE.md' (& $card 'T9-DONE' "requirements:`n  - R1. The x shall y.`nacceptance:`n  - `"1. [R9] x`"`nplan_ref: docs/x.md`ndepends_on: [T9-OK]`n" "title: x`nstatus: merged`n")
  & $put 'specs/tasks/T9-OLD.md' (& $card 'T9-OLD' "requirements:`n  - R1. The x shall y.`nacceptance:`n  - `"1. [R2] x`"`ndepends_on: [T9-GONE]`n" "title: x`nstatus: todo # `u{5df2}`u{9000}`u{5f79}`n")
  & $g add -A; & $g commit -qm base; & $g tag base; & $g checkout -qb ahead; & $edit 'specs/tasks/T9-OLD.md' '\[R2\]' '[R1]'; & $edit 'specs/tasks/T9-OLD.md' 'depends_on: \[T9-GONE\]\n' ''; & $g commit -qam ahead
  $run = { param($Name, [scriptblock]$Change, [string[]]$Want, $Code, $BaseRef = 'base', $Entry = $opt.Entry)
    if ($Name -notmatch $opt.Case) { return }
    & $g checkout -qf --detach base; & $g clean -qfdx; & $Change; & $g add -A; & $g commit -q --allow-empty -m case; $script:cases++
    $got = @(& pwsh -NoProfile -File $PSCommandPath -AidlcEntry $Entry -Base $BaseRef -RepoPath $fx 2>&1 | ForEach-Object { "$_" -replace '^(\[RATCHET-(?:PASS|BLOCK)\]).*', '$1' -replace '^(\[RATCHET-[A-Z]+\] [^:]+:) .*?(\[CARD-[A-Z0-9-]+\]).*', '$1 $2' }); $exit = $LASTEXITCODE
    $got = @($got | Where-Object { $_ -notlike '[[]RATCHET-BASE]*' } | Sort-Object -CaseSensitive)
    if ($exit -ne $Code -or ($got -join "`n") -cne (@($Want | Sort-Object -CaseSensitive) -join "`n")) { $script:failed += $Name; Write-Host "[RATCHET-SELF-CHECK-FAIL] $Name (exit $exit)`n$($got -join "`n")" } }
  $h = '[RATCHET-HISTORICAL] T9-DONE: [CARD-REQ-DANGLING]', '[RATCHET-HISTORICAL] T9-OLD: [CARD-REQ-DANGLING]', '[RATCHET-HISTORICAL] T9-OLD: [CARD-REF-DANGLING]'
  & $run 'pass: a new clean card against the merge base as base' { & $put 'specs/tasks/T9-NEW.md' (& $card 'T9-NEW'); & $edit 'aidlc.config.json' '"maxWorkers":2' '"maxWorkers":3' } (@($h) + '[RATCHET-PASS]') 0 'ahead'
  & $run 'pass: an unchanged card moves to the archive' { & $g mv specs/tasks/T9-OLD.md specs/archive/tasks/ } @($h[0], '[RATCHET-PASS]') 0
  & $run 'pass: a card with history closes' { & $edit 'specs/tasks/T9-OLD.md' 'status: todo.*' 'status: merged' } (@($h) + '[RATCHET-PASS]') 0
  & $run 'pass: an edited merged card keeps its history' { & $edit 'specs/tasks/T9-DONE.md' 'title: x' 'title: y' } (@($h) + '[RATCHET-PASS]') 0
  & $run 'pass: a new card replaces a card with history' { & $put 'specs/tasks/T9-NEW.md' (& $card 'T9-NEW' '' "title: y (replaces T9-OLD)`nstatus: todo`n"); & $edit 'specs/tasks/T9-OLD.md' 'id: T9-OLD' "id: T9-OLD`nsuperseded_by: T9-NEW" } (@($h) + '[RATCHET-PASS]') 0
  foreach ($s in @(@('REQ-DANGLING', "acceptance:`n  - `"1. [R2] x`"`n"), @('REQ-DUPLICATE', "requirements:`n  - R1. The x shall y.`n  - R1. The x shall z.`n"), @('PLAN-REF', "plan_ref: docs/x.md`n"),
      @('SWEEP', "  - a`n  - b`n  - c`n  - d`n  - e`n"), @('ACCEPTANCE', "review_gate: codex`n"), @('FM-COMMENT-CUT', "budget: 3 #12`n"), @('TIER-LOWER', "tier: 0`n"), @('SCHEMA', ''))) {
    $text = if ($s[0] -eq 'SCHEMA') { $bad -replace 'T9-BAD', 'T9-NEW' } else { & $card 'T9-NEW' $s[1] }; $who = if ($s[0] -eq 'SCHEMA') { 'T9-NEW.md' } else { 'T9-NEW' }
    & $run "block: a new card with [CARD-$($s[0])]" { & $put 'specs/tasks/T9-NEW.md' $text } (@($h) + "[RATCHET-CHANGED] ${who}: [CARD-$($s[0])]" + '[RATCHET-BLOCK]') 1 }
  & $run 'block: a changed active card keeps its history' { & $edit 'specs/tasks/T9-OLD.md' 'title: x' 'title: y' } (@($h[0]) + ($h[1, 2] -replace 'HISTORICAL', 'CHANGED') + '[RATCHET-BLOCK]') 1
  & $run 'block: remove one finding, add one' { & $put 'specs/tasks/T9-GONE.md' (& $card 'T9-GONE'); & $g rm -q specs/tasks/T9-OK.md } @($h[0, 1] + '[RATCHET-NEW] T9-DONE: [CARD-REF-DANGLING]' + '[RATCHET-BLOCK]') 1
  & $run 'block: a second copy of a historical finding' { & $edit 'specs/tasks/T9-DONE.md' '(- "1\. \[R9\] x")' "`$1`n  - `"2. [R9] y`"" } (@($h) + '[RATCHET-NEW] T9-DONE: [CARD-REQ-DANGLING]' + '[RATCHET-RAW] T9-DONE: [CARD-REQ-DANGLING]' + '[RATCHET-BLOCK]') 1
  & $run 'block: a copy of an active card in the archive' { Copy-Item -LiteralPath (Join-Path $fx 'specs/tasks/T9-OK.md') -Destination (Join-Path $fx 'specs/archive/tasks') } (@($h) + '[RATCHET-CHANGED] T9-OK: [CARD-ID-DUPLICATE]' + '[RATCHET-BLOCK]') 1
  & $run 'block: a new card whose id differs from its file name' { & $put 'specs/tasks/T9-FILE.md' (& $card 'T9-OTHER') } (@($h) + '[RATCHET-CHANGED] T9-OTHER: [CARD-ID-FILENAME]' + '[RATCHET-BLOCK]') 1
  & $run 'block: an archive move that adds a finding' { & $g rm -q specs/tasks/T9-OK.md; & $put 'specs/archive/tasks/T9-OK.md' (& $card 'T9-OK' "acceptance:`n  - `"1. [R2] x`"`n") } (@($h) + '[RATCHET-RAW] T9-OK: [CARD-REQ-DANGLING]' + '[RATCHET-BLOCK]') 1
  & $run 'block: a broken card added to the archive' { & $put 'specs/archive/tasks/T9-BAD.md' $bad } (@($h) + '[RATCHET-RAW] T9-BAD.md: [CARD-SCHEMA]' + '[RATCHET-BLOCK]') 1
  foreach ($s in @(@('a close that hides', "status: merged$plan"), @('a superseded_by that hides', "status: todo`nsuperseded_by: T9-DONE$plan"), @('a close with a space before the colon that hides', "status : merged$plan"),
      @('a superseded_by with a tab before the colon that hides', "status: todo`nsuperseded_by`t: T9-DONE$plan"))) {
    & $run "block: $($s[0]) a new plan_ref" { & $edit 'specs/tasks/T9-OK.md' 'status: todo' $s[1] } (@($h) + '[RATCHET-RAW] T9-OK: [CARD-PLAN-REF]' + '[RATCHET-BLOCK]') 1 }
  & $run 'block: an archived card whose id differs from its file name' { & $put 'specs/archive/tasks/T9-FILE.md' ((& $card 'T9-OTHER') + "superseded_by: $('{' * 2)X$('}' * 2)`n") } (@($h) + '[RATCHET-RAW] T9-OTHER: [CARD-ID-FILENAME]' + '[RATCHET-RAW] T9-OTHER: [CARD-TOKEN-LITERAL]' + '[RATCHET-BLOCK]') 1
  & $run 'fail closed: the candidate changes a validator key' { & $edit 'aidlc.config.json' '"plansDir":"plans"' '"plansDir":"docs/plans"' } @('[RATCHET-FAIL] the candidate changes plansDir in aidlc.config.json') 2
  & $run 'fail closed: a base with no merge base' {} @('[RATCHET-FAIL] -Base T9-NONE and HEAD have no merge base') 2 'T9-NONE'
  & $run 'fail closed: a missing aidlc entry' {} @("[RATCHET-FAIL] [CENSUS-FAIL] no aidlc entry at '$fx/none.mjs'") 2 'base' "$fx/none.mjs"
  & $run 'fail closed: a tree without specs/archive/tasks' { & $g rm -q specs/archive/tasks/T9-ARCH.md } @('[RATCHET-FAIL] git archive of the candidate failed') 2
} finally { Remove-Item -LiteralPath $fx -Recurse -Force -ErrorAction SilentlyContinue }
if ($script:failed) { Write-Host "[RATCHET-SELF-CHECK-FAIL] $($script:failed.Count) of $($script:cases) cases failed"; exit 1 }
Write-Host "[RATCHET-SELF-CHECK-PASS] $($script:cases) cases"; exit 0
