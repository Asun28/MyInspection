# DoD of specs/tasks/T0-SELFTEST-START-OUTPUT.md (issue #723). It reads scripts/selftest.ps1 as a syntax tree: no start call
# discards its output, and each skip line names the checks of its block. Invoke-FixtureStart then runs against a stub task.ps1.
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'; $PSNativeCommandUseErrorActionPreference = $false
$bad = [System.Collections.Generic.List[string]]::new()
$ast = [System.Management.Automation.Language.Parser]::ParseFile((Convert-Path -LiteralPath 'scripts/selftest.ps1'), [ref]$null, [ref]$null)
$commands = @($ast.FindAll({ param($n) $n -is [System.Management.Automation.Language.CommandAst] }, $true))
$lost = @($commands | Where-Object { ($_.Extent.Text -match '-Phase start\b' -or $_.GetCommandName() -eq 'Invoke-FixtureStart') -and @($_.Redirections | Where-Object { $_.Extent.Text -match '\$null' }).Count })
if ($lost.Count) { $bad.Add("discarded: $($lost.Count) start calls send output to `$null, lines $(($lost | ForEach-Object { $_.Extent.StartLineNumber }) -join ', ')") }
$calls = @($commands | Where-Object { $_.GetCommandName() -eq 'Invoke-FixtureStart' }).Count
if ($calls -lt 21) { $bad.Add("calls: $calls calls of Invoke-FixtureStart, expected at least 21") }

$skips = @($ast.FindAll({ param($n) $n -is [System.Management.Automation.Language.IfStatementAst] -and $n.ElseClause -and $n.ElseClause.Extent.Text.StartsWith('{ Write-Warning') -and $n.ElseClause.Extent.Text.Contains('[CHECKS-SKIPPED]') }, $true))
if ($skips.Count -ne 6) { $bad.Add("skips: $($skips.Count) blocks name the checks they skip, expected 6") }
foreach ($s in $skips) {
  $line = "$(. ([scriptblock]::Create("if (`$false) { } else $($s.ElseClause.Extent.Text)")) 3>&1)"
  $printed = @([regex]::Matches($s.Clauses[0].Item2.Extent.Text, "Write-Host ['`"]  (15[a-z]+\d*'?(?:\(T68\))?)") | ForEach-Object { $_.Groups[1].Value } | Sort-Object -Unique)
  if ($s.Clauses[0].Item2.Extent.Text.Contains('$shipExit = ')) { $printed += '15b' }   # 15b prints its result without its label
  $named = @([regex]::Matches($line, "15[a-z]+\d*'?(?:\(T68\))?") | ForEach-Object { $_.Value })
  $gap = @(Compare-Object $printed $named | ForEach-Object { "$($_.InputObject) $(if ($_.SideIndicator -eq '<=') { 'missing' } else { 'not in the block' })" })
  if ($gap.Count) { $bad.Add("skips: line $($s.ElseClause.Extent.StartLineNumber): $($gap -join ', ')") }
}

$helper = @($ast.FindAll({ param($n) $n -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $n.Name -eq 'Invoke-FixtureStart' }, $true))
if ($helper.Count -ne 1) { $bad.Add('helper: scripts/selftest.ps1 has no Invoke-FixtureStart') }
else {
  . ([scriptblock]::Create($helper[0].Extent.Text))
  $root = Join-Path ([System.IO.Path]::GetTempPath()) "dod-723-$PID"; New-Item -ItemType Directory -Force (Join-Path $root 'scripts') | Out-Null
  Set-Content (Join-Path $root 'scripts/task.ps1') -Encoding utf8 -Value 'param($TaskId, $Phase, [switch]$TakeOver) "stub $Phase takeover=$TakeOver"; [Console]::Error.WriteLine("stub stderr"); "stub last line"; if ($TaskId -eq "T0-REFUSED") { throw "stub reason" }; if ($TaskId -ne "T0-NOTREE") { New-Item -ItemType Directory -Force (Join-Path $PSScriptRoot "../wt/$TaskId") | Out-Null }; if ($TaskId -eq "T0-LATE") { exit 7 }'
  try {
    foreach ($c in @(
        @{ Id = 'T0-REFUSED'; Exit = 1; Want = '(?s)^\[FIXTURE-START\] .* T0-REFUSED exited 1, worktree built=False .*stub start takeover=False.*stub reason' },
        @{ Id = 'T0-REFUSED'; Exit = 1; Take = $true; Want = '(?s)exited 1, .*stub start takeover=True.*stub reason' },
        @{ Id = 'T0-NOTREE'; Exit = 0; Want = '(?s)T0-NOTREE exited 0, worktree built=False .*stub start' },
        @{ Id = 'T0-LATE'; Exit = 7; Want = '(?s)T0-LATE exited 7, worktree built=True .*stub start' },
        @{ Id = 'T0-BUILT'; Exit = 0; Want = '' },
        @{ Id = 'T0-NOTREE'; Exit = 0; Path = (Join-Path $root 'wt/T0-BUILT'); Want = '' })) {
      $a = @{ Root = $root; Id = $c.Id; TakeOver = $c.ContainsKey('Take') }; if ($c.ContainsKey('Path')) { $a.Worktree = $c.Path }
      $out = @(Invoke-FixtureStart @a *>&1); $code = $LASTEXITCODE
      $ok = $code -eq $c.Exit -and $(if ($c.Want) { $out.Count -eq 1 -and $out[0] -is [System.Management.Automation.WarningRecord] -and -not @($c.Want, 'stub stderr', 'stub last line' | Where-Object { "$($out[0])" -notmatch $_ }).Count } else { $out.Count -eq 0 })
      if (-not $ok) { $bad.Add("helper: $($c.Id) exit=$code records=$($out.Count) $(if ($out.Count) { $out[0].GetType().Name }): $($out -join ' / ')") }
    }
  } finally { Remove-Item -LiteralPath $root -Recurse -Force -ErrorAction SilentlyContinue }
}
if ($bad.Count) { $bad | ForEach-Object { Write-Host "[DOD-FAIL] $_" }; exit 1 }
Write-Host "[DOD-START-OUTPUT-PASS] calls=$calls discarded=0 skips=$($skips.Count) helper cases=6"
exit 0
