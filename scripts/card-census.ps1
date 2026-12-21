#requires -Version 7
<#
.SYNOPSIS
  Read-only census of the task cards (issue #603): the class of each card and the validators that block it.
.DESCRIPTION
  -AidlcEntry <aidlc checkout>/bin/aidlc.js [-RepoPath <checkout>] runs `aidlc -C <checkout> cards validate --worktree`,
  `goal list` and `orch holds` through that entry, and the checkout's check-cards.ps1. It writes no file. A card gets
  the first class that fits: merged; superseded (superseded_by set); prose-retired (its status comment contains U+9000
  U+5F79, "retired"); owned (an open aidlc goal or an orch hold names it, or status in-progress or in-review);
  dependency-blocked (a depends_on id that no merged card has); ready; archived (a card of specs/archive/tasks).
  Prose retirement is a report only: aidlc and the orchestrator still read such a card as todo. A validator blocks a
  card that its blocking findings, registry errors or error lines name. Prints [CENSUS-AIDLC], one [CENSUS-CARD] line
  per blocked card, one [CENSUS] line per class and [CENSUS-PASS], and exits 0. Prints [CENSUS-FAIL] and exits 2 when
  a tool gives no usable answer, as the -SelfCheck cases list. -SelfCheck prints [CENSUS-SELF-CHECK-PASS].
  -AsLibrary only defines the functions.
#>
[CmdletBinding()]
param([string]$AidlcEntry, [string]$RepoPath = (Get-Location).Path, [switch]$SelfCheck, [switch]$AsLibrary)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot '_encoding.ps1')
. (Join-Path $PSScriptRoot '_cards.ps1')   # Get-FrontMatter, Get-Scalar, Get-UncommentedValue, Get-YamlListItems
function Invoke-CensusAidlc([string]$Entry, [string]$Repo, [string[]]$CliArgs) {
  if (-not $Entry -or -not (Test-Path -LiteralPath $Entry -PathType Leaf)) { throw "[CENSUS-FAIL] no aidlc entry at '$Entry'" }
  $text = (& node $Entry -C $Repo --json @CliArgs 2>$null) -join "`n"; $code = $LASTEXITCODE
  try { $json = $text | ConvertFrom-Json -AsHashtable -NoEnumerate } catch { $json = $null }; if ($null -eq $json) { throw "[CENSUS-FAIL] aidlc $($CliArgs -join ' ') printed no JSON (exit $code)" }
  return @{ Exit = $code; Json = $json }
}
# The answer of `aidlc cards validate --worktree` for the checkout, checked before any use.
function Get-CensusValidation([string]$Entry, [string]$Repo) {
  $r = Invoke-CensusAidlc $Entry $Repo @('cards', 'validate', '--worktree'); $j = $r.Json
  if ($r.Exit -notin 0, 1 -or $j -isnot [Collections.IDictionary] -or $j['ok'] -isnot [bool] -or $j['blocking'] -isnot [array] -or $j['errors'] -isnot [array] -or $j['findings'] -isnot [Collections.IDictionary]) { throw "[CENSUS-FAIL] aidlc cards validate exited $($r.Exit), or its JSON lacks ok, blocking, errors or findings" }
  $n = @($j['blocking']).Count + @($j['errors']).Count
  if ($j['ok'] -ne ($n -eq 0)) { throw "[CENSUS-FAIL] aidlc ok=$($j['ok']) disagrees with $n findings" }
  return $j
}
# The cards of open aidlc goals and of orch holds: the ownership the orchestrator reads, live claims left out.
function Get-CensusOwned([string]$Entry, [string]$Repo) {
  $g = Invoke-CensusAidlc $Entry $Repo @('goal', 'list'); $h = Invoke-CensusAidlc $Entry $Repo @('orch', 'holds')
  if ($g.Exit -ne 0 -or $g.Json -isnot [array] -or $h.Exit -ne 0 -or $h.Json -isnot [Collections.IDictionary] -or $h.Json['holds'] -isnot [array] -or
    @($g.Json | Where-Object { $_['terminal'] -isnot [bool] -or $_['state'] -isnot [string] -or $_['cards'] -isnot [array] -or @($_['cards'] | Where-Object { $_ -isnot [string] }).Count }).Count -or @($h.Json['holds'] | Where-Object { $_['card'] -isnot [string] }).Count) { throw '[CENSUS-FAIL] aidlc goal list or orch holds failed or printed an unexpected shape' }
  return @(@($g.Json | Where-Object { -not $_['terminal'] -and $_['state'] -ne 'DONE' } | ForEach-Object { $_['cards'] }) + @($h.Json['holds'] | ForEach-Object { $_['card'] }))
}
# The live card ids that the error lines of check-cards name; a failing exit that names none fails closed.
function Get-CensusCheckCardsBlocked([string]$Repo, [string[]]$Ids) {
  $lines = @(& pwsh -NoProfile -File (Join-Path $Repo 'scripts/check-cards.ps1') 2>&1 | ForEach-Object { "$_" }); $code = $LASTEXITCODE
  if ($code -eq 0) { return @() }
  $from = [Array]::LastIndexOf($lines, "`u{9519}`u{8BEF}`u{FF1A}")   # the header of the error lines
  $named = if ($from -lt 0) { @() } else { @([regex]::Matches(($lines[$from..($lines.Count - 1)] -join "`n"), 'T\d+-[A-Z0-9-]+') | ForEach-Object { $_.Value.TrimEnd('-') } | Where-Object { $_ -in $Ids } | Select-Object -Unique) }
  if ($code -ne 1 -or -not $named) { throw "[CENSUS-FAIL] check-cards exited $code, or it exited 1 and named no live card" }
  return $named
}
function Get-CensusCards([string]$Dir) {
  foreach ($f in @(Get-ChildItem -LiteralPath $Dir -Filter *.md -File -ErrorAction SilentlyContinue | Where-Object Name -NotLike '_*')) {
    $fm = "$(Get-FrontMatter (Get-Content -Raw -LiteralPath $f.FullName))"; $line = "$(Get-Scalar $fm 'status')"
    [pscustomobject]@{ Id = $f.BaseName; Line = $line; Status = Get-UncommentedValue $line; By = Get-UncommentedValue (Get-Scalar $fm 'superseded_by'); Deps = @(Get-YamlListItems $fm 'depends_on') }
  }
}
function Get-CensusClass($Card, [string[]]$Owned, [string[]]$Merged) {
  if ($Card.Status -eq 'merged') { 'merged' } elseif ($Card.By) { 'superseded' } elseif ($Card.Line -match '#.*\u9000\u5f79') { 'prose-retired' }
  elseif ($Card.Id -in $Owned -or $Card.Status -in 'in-progress', 'in-review') { 'owned' }
  elseif (@($Card.Deps | Where-Object { $_ -notin $Merged }).Count) { 'dependency-blocked' } else { 'ready' }
}
function Invoke-CardCensus([string]$Entry, [string]$Repo) {
  $live = @(Get-CensusCards (Join-Path $Repo 'specs/tasks')); $archived = @(Get-CensusCards (Join-Path $Repo 'specs/archive/tasks'))
  $v = Get-CensusValidation $Entry $Repo; $owned = Get-CensusOwned $Entry $Repo; $aidlc = @{}
  foreach ($l in @($v['blocking']) + @($v['errors'])) { if ("$l" -notmatch '^(T\d+-[A-Z0-9-]+?)(?:\.md)?: .*?(\[[A-Z0-9-]+\])') { throw "[CENSUS-FAIL] aidlc finding names no card: $l" }; $aidlc[$Matches[1]] += @($Matches[2]) }
  $stray = @($aidlc.Keys | Where-Object { $_ -notin @(@($live) + @($archived) | ForEach-Object { $_.Id }) }); if ($stray) { throw "[CENSUS-FAIL] aidlc names $($stray -join ', '), which no card file has" }
  $cc = @(Get-CensusCheckCardsBlocked $Repo @($live | ForEach-Object { $_.Id }))
  $merged = @(@($live) + @($archived) | Where-Object Status -EQ 'merged' | ForEach-Object { $_.Id })
  $rows = @($live | ForEach-Object { [pscustomobject]@{ Id = $_.Id; Class = Get-CensusClass $_ $owned $merged } }) + @($archived | ForEach-Object { [pscustomobject]@{ Id = $_.Id; Class = 'archived' } })
  "[CENSUS-AIDLC] entry=$Entry version=$((& node $Entry --version 2>$null) -join ' ')"
  foreach ($r in $rows | Where-Object { $aidlc.ContainsKey($_.Id) -or $_.Id -in $cc }) { "[CENSUS-CARD] id=$($r.Id) class=$($r.Class) aidlc=$(if ($aidlc.ContainsKey($r.Id)) { @($aidlc[$r.Id] | Select-Object -Unique) -join ',' } else { '-' }) check-cards=$(if ($r.Id -in $cc) { 'block' } else { '-' })" }
  foreach ($k in 'merged', 'superseded', 'prose-retired', 'owned', 'dependency-blocked', 'ready', 'archived') { $in = @($rows | Where-Object Class -EQ $k | ForEach-Object { $_.Id })
    $a = @($in | Where-Object { $aidlc.ContainsKey($_) }); $c = @($in | Where-Object { $_ -in $cc }); "[CENSUS] class=$k cards=$($in.Count) aidlc=$($a.Count) check-cards=$($c.Count) both=$(@($a | Where-Object { $_ -in $c }).Count)" }
  "[CENSUS-PASS] cards=$($rows.Count) aidlc=$($aidlc.Count) check-cards=$($cc.Count)"
}
if ($AsLibrary) { return }
if (-not $SelfCheck) {
  try { Invoke-CardCensus $AidlcEntry (Resolve-Path -LiteralPath $RepoPath).Path; exit 0 }
  catch { $m = "$($_.Exception.Message)"; if (-not $m.StartsWith('[CENSUS-FAIL]')) { $m = "[CENSUS-FAIL] $m" }; $m; exit 2 }
}
# Self-check: a card per class (T9-MERGED, T9-SUPER, T9-RETIRED and T9-OWNED fit the next class too), the real check-cards, a stub aidlc.
$t = Join-Path ([IO.Path]::GetTempPath()) "card-census-$PID"; $env:CENSUS_REPO = $t; $script:failed = @(); $script:cases = 0
try {
  $null = New-Item -ItemType Directory -Force (Join-Path $t 'specs/tasks'), (Join-Path $t 'specs/archive/tasks'), (Join-Path $t 'scripts')
  foreach ($s in '_encoding.ps1', '_cards.ps1', 'check-cards.ps1') { Copy-Item -LiteralPath (Join-Path $PSScriptRoot $s) -Destination (Join-Path $t 'scripts') }
  $card = { param($Dir, $Id, $Status, $More = '', $Dod = "dod_command: pwsh -NoProfile -File scripts/x.ps1`n") Set-Content -LiteralPath (Join-Path $t "$Dir/$Id.md") -Value "---`nid: $Id`ntitle: x`nstatus: $Status`n$More$($Dod)allow_paths:`n  - scripts/x.ps1`n---`n" }
  $retired = "todo # `u{5df2}`u{9000}`u{5f79}"; & $card 'specs/archive/tasks' 'T9-ARCH' 'merged'; & $card 'specs/tasks' 'T9-MERGED' 'merged' "superseded_by: T9-READY`n"
  & $card 'specs/tasks' 'T9-SUPER' $retired "superseded_by: T9-READY`n"; & $card 'specs/tasks' 'T9-RETIRED' $retired; & $card 'specs/tasks' 'T9-OWNED' 'todo' "depends_on: [T9-READY]`n"
  & $card 'specs/tasks' 'T9-HELD' 'todo'; & $card 'specs/tasks' 'T9-DOING' 'in-progress'
  & $card 'specs/tasks' 'T9-BLOCKED' 'todo' "depends_on: [T9-READY]`n"; & $card 'specs/tasks' 'T9-READY' 'todo' "depends_on: [T9-ARCH]`n"; & $card 'specs/tasks' 'T9-BAD' 'todo' '' ''
  $stub = Join-Path $t 'stub-aidlc.mjs'
  Set-Content -LiteralPath $stub -Value @'
const a = process.argv.slice(2), m = process.env.CENSUS_STUB, say = (v, c = 0) => { console.log(typeof v === 'string' ? v : JSON.stringify(v)); process.exit(c); };
if (a.includes('--version')) say('9.9.9');
if (a.indexOf('-C') < 0 || a[a.indexOf('-C') + 1] !== process.env.CENSUS_REPO) say('no -C <checkout>', 1);
const f = { 'goal-terminal-type': { terminal: 'false' }, 'goal-state-type': { state: 42 }, 'goal-cards-type': { cards: 'T9-OWNED' }, 'goal-card-number': { cards: [42] }, 'goal-card-null': { cards: [null] }, 'goal-card-object': { cards: [{}] } }[m];
if (a.includes('goal') && f) say([{ state: 'BUILD', terminal: false, cards: ['T9-OWNED'], ...f }]);
if (a.includes('goal')) say(m === 'goal-object' ? { state: 'BUILD', terminal: false, cards: ['T9-OWNED'] } : m === 'goal-member' ? [{}] : [{ state: 'BUILD', terminal: false, cards: ['T9-OWNED', 'T9-RETIRED'] }, { state: 'DONE', terminal: false, cards: ['T9-READY'] }, { state: 'STOPPED', terminal: true, cards: ['T9-BLOCKED'] }], m === 'goal-exit' ? 1 : 0);
if (a.includes('holds')) say(m === 'holds-array' ? [{ card: 'T9-HELD' }] : { holds: m === 'holds-shape' ? { card: 'T9-HELD' } : m === 'holds-member' ? [{}] : [{ card: 'T9-HELD' }] }, m === 'holds-exit' ? 1 : 0);
if (m === 'text' || !a.includes('--worktree')) say('check-cards: FAIL', 1);
if (m === 'array') say([], 1);
const v = { ok: m === 'ok-true', cards: 10, blocking: ['T9-RETIRED: [CARD-REQ-DANGLING] acceptance cites [R2]', 'T9-MERGED: [CARD-PLAN-REF] plan_ref x'].concat(m === 'stray' ? ['T9-GONE: [CARD-SWEEP] x'] : m === 'garbled' ? ['no card here'] : []), errors: ['T9-BAD.md: card schema violation [CARD-SCHEMA]'], findings: {} };
if (m?.startsWith('no-')) delete v[m.slice(3)]; if (m?.startsWith('bad-')) v[m.slice(4)] = 'x';
say(v, m === 'exit-3' ? 3 : 1);
'@
  $case = { param($Name, $Mode, [string[]]$Want, $Code, $Entry = $stub)
    $env:CENSUS_STUB = $Mode; $got = @(& pwsh -NoProfile -File $PSCommandPath -AidlcEntry $Entry -RepoPath $t 2>&1 | ForEach-Object { "$_" }); $exit = $LASTEXITCODE; $script:cases++
    if ($exit -ne $Code -or ($got -join "`n") -cne ($Want -join "`n")) { $script:failed += $Name; Write-Host "[CENSUS-SELF-CHECK-FAIL] $Name (exit $exit)`n$($got -join "`n")" } }
  & $case 'census: one class per card and the blocks of each validator' '' @("[CENSUS-AIDLC] entry=$stub version=9.9.9", '[CENSUS-CARD] id=T9-BAD class=ready aidlc=[CARD-SCHEMA] check-cards=block',
    '[CENSUS-CARD] id=T9-MERGED class=merged aidlc=[CARD-PLAN-REF] check-cards=-', '[CENSUS-CARD] id=T9-RETIRED class=prose-retired aidlc=[CARD-REQ-DANGLING] check-cards=-',
    '[CENSUS] class=merged cards=1 aidlc=1 check-cards=0 both=0', '[CENSUS] class=superseded cards=1 aidlc=0 check-cards=0 both=0', '[CENSUS] class=prose-retired cards=1 aidlc=1 check-cards=0 both=0',
    '[CENSUS] class=owned cards=3 aidlc=0 check-cards=0 both=0', '[CENSUS] class=dependency-blocked cards=1 aidlc=0 check-cards=0 both=0', '[CENSUS] class=ready cards=2 aidlc=1 check-cards=1 both=1',
    '[CENSUS] class=archived cards=1 aidlc=0 check-cards=0 both=0', '[CENSUS-PASS] cards=10 aidlc=3 check-cards=1') 0
  & $case 'fail closed: no aidlc entry' '' @("[CENSUS-FAIL] no aidlc entry at '$t/none.mjs'") 2 "$t/none.mjs"
  & $case 'fail closed: aidlc cards validate exits 3' 'exit-3' @('[CENSUS-FAIL] aidlc cards validate exited 3, or its JSON lacks ok, blocking, errors or findings') 2
  & $case 'fail closed: aidlc cards validate prints text' 'text' @('[CENSUS-FAIL] aidlc cards validate --worktree printed no JSON (exit 1)') 2
  foreach ($s in @('ok', 'blocking', 'errors', 'findings' | ForEach-Object { "no-$_"; "bad-$_" }) + 'array') { & $case "fail closed: aidlc JSON $s" $s @('[CENSUS-FAIL] aidlc cards validate exited 1, or its JSON lacks ok, blocking, errors or findings') 2 }
  & $case 'fail closed: aidlc ok true beside blocking findings' 'ok-true' @('[CENSUS-FAIL] aidlc ok=True disagrees with 3 findings') 2
  & $case 'fail closed: an aidlc finding for an id that no card file has' 'stray' @('[CENSUS-FAIL] aidlc names T9-GONE, which no card file has') 2
  & $case 'fail closed: an aidlc finding that names no card' 'garbled' @('[CENSUS-FAIL] aidlc finding names no card: no card here') 2
  foreach ($s in 'goal-object', 'goal-exit', 'goal-member', 'goal-terminal-type', 'goal-state-type', 'goal-cards-type', 'goal-card-number', 'goal-card-null', 'goal-card-object',
    'holds-array', 'holds-shape', 'holds-member', 'holds-exit') { & $case "fail closed: aidlc ownership $s" $s @('[CENSUS-FAIL] aidlc goal list or orch holds failed or printed an unexpected shape') 2 }
  $lib = @(& pwsh -NoProfile -Command ". '$PSCommandPath' -AsLibrary; [bool](Get-Command Get-CensusValidation -ErrorAction SilentlyContinue); 'after'" 2>&1 | ForEach-Object { "$_" }); $script:cases++
  if (($lib -join ',') -cne 'True,after') { $script:failed += 'library: -AsLibrary defines the functions and runs no census'; Write-Host "[CENSUS-SELF-CHECK-FAIL] library: -AsLibrary defines the functions and runs no census`n$($lib -join "`n")" }
  foreach ($s in @(@(1, 'T9-NONE', 'fails and names no card'), @(3, 'T9-READY', 'exits 3 and names a card'))) {   # a stub check-cards replaces the real one
    Set-Content -LiteralPath (Join-Path $t 'scripts/check-cards.ps1') -Value "Write-Host `"`u{9519}`u{8BEF}`u{FF1A}``n  - rule $($s[1]) broken``ncheck-cards: FAIL`"; exit $($s[0])"
    & $case "fail closed: check-cards $($s[2])" '' @("[CENSUS-FAIL] check-cards exited $($s[0]), or it exited 1 and named no live card") 2 }
} finally { Remove-Item -LiteralPath $t -Recurse -Force -ErrorAction SilentlyContinue; $env:CENSUS_STUB = $null; $env:CENSUS_REPO = $null }
if ($script:failed) { Write-Host "[CENSUS-SELF-CHECK-FAIL] $($script:failed.Count) of $($script:cases) cases failed"; exit 1 }
Write-Host "[CENSUS-SELF-CHECK-PASS] $($script:cases) cases"; exit 0
