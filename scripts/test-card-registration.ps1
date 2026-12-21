# Self-check of scripts/report-card-registration.ps1 (issue #667). Each case builds commits in a temporary
# repository, runs the report in a child pwsh, and compares exit 0 and every [CARD-REG-*] line it prints.
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$report = Join-Path $PSScriptRoot 'report-card-registration.ps1'
$repo = Join-Path ([IO.Path]::GetTempPath()) "card-reg-$PID"
$script:failed = 0; $script:cases = 0
function Invoke-G { $o = & git -C $repo -c user.name=t -c user.email=t@t -c core.autocrlf=false @args; if ($LASTEXITCODE) { throw "git $args" }; $o }
function Set-Card([string]$Name, [string[]]$Body) { Set-Content -LiteralPath "$repo/specs/tasks/$Name" -Value $Body }
function New-Head([scriptblock]$Change) { Invoke-G checkout -q --detach $base; & $Change; Invoke-G add -A; Invoke-G commit -q -m case; Invoke-G rev-parse HEAD }
function Test-Case([string]$Name, [string[]]$Arguments, [string[]]$Want) {
    Push-Location $repo
    try { $got = @(& pwsh -NoProfile -File $report @Arguments 2>&1 | ForEach-Object { "$_" } | Where-Object { $_ -match '\[CARD-REG-' }); $code = $LASTEXITCODE }
    finally { Pop-Location }
    $script:cases++
    if ($code -ne 0 -or ($got -join "`n") -cne ($Want -join "`n")) { $script:failed++; Write-Host "FAIL $Name - exit $code, got: $($got -join ' | ')" }
    else { Write-Host "ok $Name" }
}
$w = '::warning::[CARD-REG-PREMATURE] specs/tasks/'
try {
    New-Item -ItemType Directory -Force "$repo/specs/tasks" | Out-Null
    Invoke-G init -q
    Set-Card 'T0-OLD.md' @('## Deliverable', '## Attempt evidence', '- ran', '## PR summary', 'done')
    Set-Card 'T0-NEXT.md' @('## Deliverable', 'x')
    Invoke-G add -A; Invoke-G commit -q -m base; $base = Invoke-G rev-parse HEAD
    $h1 = New-Head { Set-Card 'T0-A.md' @('# T0-A', '## Deliverable', 'x', '## PR summary') }
    Test-Case 'PR summary alone, empty section' @('-Base', $base, '-Head', $h1) @("${w}T0-A.md:4: ## PR summary", '[CARD-REG-REPORT] added=1 findings=1')
    $h = New-Head { Set-Card 'T1-B.md' @('## Attempt evidence', '- ran') }
    Test-Case 'Attempt evidence alone' @('-Base', $base, '-Head', $h) @("${w}T1-B.md:1: ## Attempt evidence", '[CARD-REG-REPORT] added=1 findings=1')
    $h = New-Head { Set-Card 'T0-C.md' @('## PR summary', 'text', '## Attempt evidence') }
    Test-Case 'both headings' @('-Base', $base, '-Head', $h) @("${w}T0-C.md:1: ## PR summary", "${w}T0-C.md:3: ## Attempt evidence", '[CARD-REG-REPORT] added=1 findings=2')
    $h = New-Head { Set-Card 'T0-D.md' @('```markdown', '## PR summary', '```', '~~~~', '~~~', '## Attempt evidence', '~~~~', '~~~', '```', '## PR summary', '~~~') }
    Test-Case 'fenced examples' @('-Base', $base, '-Head', $h) @('[CARD-REG-REPORT] added=1 findings=0')
    $h = New-Head { Set-Card 'T0-E.md' @('## Deliverable', '### PR summary', '    ## Attempt evidence', '## PR summary draft'); Set-Card 'T2-F.md' @('## PR summary') }
    Test-Case 'clean addition: near misses and a T2 card' @('-Base', $base, '-Head', $h) @('[CARD-REG-REPORT] added=1 findings=0')
    $h = New-Head { Set-Card 'T0-NEXT.md' @('## Deliverable', '## Attempt evidence', '- ran', '## PR summary') }
    Test-Case 'later evidence edit' @('-Base', $base, '-Head', $h) @('[CARD-REG-REPORT] added=0 findings=0')
    $moved = New-Head { Remove-Item -LiteralPath "$repo/specs/tasks/T0-OLD.md" }
    Test-Case 'base moved on: merge base' @('-Base', $moved, '-Head', $h) @('[CARD-REG-REPORT] added=0 findings=0')
    $h = New-Head { Invoke-G mv specs/tasks/T0-OLD.md specs/tasks/T0-OLD2.md }
    Test-Case 'renamed card' @('-Base', $base, '-Head', $h) @('[CARD-REG-REPORT] added=0 findings=0')
    Test-Case 'registration commit' @('-Commit', $h1) @("${w}T0-A.md:4: ## PR summary", '[CARD-REG-REPORT] added=1 findings=1')
    Test-Case 'unavailable: root commit' @('-Commit', $base) @("::warning::[CARD-REG-UNAVAILABLE] git rev-parse --verify $base^1 failed (exit 128)")
    Test-Case 'unavailable: unknown base' @('-Base', ('0' * 40), '-Head', $h1) @("::warning::[CARD-REG-UNAVAILABLE] git merge-base $('0' * 40) $h1 failed (exit 128)")
    Test-Case 'unavailable: no comparison' @() @('::warning::[CARD-REG-UNAVAILABLE] no comparison: pass -Base and -Head, -Commit, or -Staged')
    Invoke-G checkout -q --detach $base; Set-Card 'T1-G.md' @('## Attempt evidence'); Invoke-G add -A
    Test-Case 'staged registration' @('-Staged') @("${w}T1-G.md:1: ## Attempt evidence", '[CARD-REG-REPORT] added=1 findings=1')
}
finally { Remove-Item -Recurse -Force -LiteralPath $repo -ErrorAction SilentlyContinue }
if ($script:failed) { Write-Host "[CARD-REG-SELFTEST-FAIL] $($script:failed) of $($script:cases) cases failed"; exit 1 }
Write-Host "[CARD-REG-SELFTEST-PASS] $($script:cases) cases"
exit 0
