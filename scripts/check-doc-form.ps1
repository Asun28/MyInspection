#requires -Version 7
# Markdown form check and block reader for the documents that selftest gates 14a, 14b and 15s(r) read (issue #604).
# It accepts a closed list of line forms and stops at the first line in any other form, so a caller gets either
# correct blocks or an error that names the file, the line and the form to write instead.
# Check a file by hand: pwsh -NoProfile -File scripts/check-doc-form.ps1 CLAUDE.md docs/DELIVERY-CHAINS.md

# Returns one string per block: a heading, list item, quote, table row, paragraph, front matter key, comment line or code line.
function Get-DocBlock([string]$Text, [string]$Name = 'text') {
  $refused = [ordered]@{ # start of a line, item or quote -> what to write instead
    '^#+( |$)'                      = 'write a heading as "# text" at column 1'
    '^([*_] *){3,}$|^[ :=|-]+$'     = 'write a rule as "---" at column 1 after a blank line, a heading as "# text", and a table with "|" at both ends of each row'
    '^[-*+]( |$)'                   = 'write a list item as "- text" with one space, indented by 3 spaces at most'
    '^[0-9]+[.)]( |$)'              = 'write a numbered item as "1. text" at column 1 with one space, not directly below a paragraph'
    '^>'                            = 'write a quote as "> text" with one space, plain text, one level deep, and the same indent on each line'
    '^\|'                           = 'start a table at column 1 below a blank line: a header row, a "|---|" row, as many cells in each row, and "|" at both ends of it'
    '^(```|~~~)'                    = 'put code between two lines of ``` at column 1'
    '^<(?!sub>[^ ])'                = 'write a comment as one line "<!-- text -->" at column 1, <sub> directly before its text, and other tags in backticks'
  }
  $blocks = [Collections.Generic.List[string]]::new()
  $lines = $Text -split '\r\n|\r|\n'
  $in = ''; $indent = ''; $bars = 0; $n = 0 # $in is the open block: '', front, code, table, text, item or quote
  foreach ($line in $lines) {
    $n++; $why = ''; $else = ''; $body = $line.TrimStart(' '); $new = $false; $next = if ($n -lt $lines.Count) { $lines[$n] } else { '' }
    if ($in -eq 'code') { if ($line -match '^ {0,3}`{3,}[ \t]*$') { $in = '' } else { $blocks.Add($line) }; continue }
    if ($line -match '[\x00-\x1f\x7f-\x9f]') { $why = 'use spaces, not a tab or another control character' }
    elseif ($line -match '^---$' -and ($n -eq 1 -or $in -in '', 'front')) { $in = if ($n -eq 1) { 'front' } else { '' }; continue }
    elseif ($in -eq 'front') {
      $new = $line -match '^[\p{L}\p{Nd}_-]+:( |$)'
      if (-not $new -and ($n -eq 2 -or $line -notmatch '^ +[^ ]')) { $why = 'write front matter as "key: text" with indented lines below it' }
    }
    elseif ($line -match '^ *$') { $in = ''; continue }
    elseif ($line -match '^(#{1,6} +[^ ]|<!--.*-->$)') { $blocks.Add($line); $in = ''; continue }
    elseif ($line -match '^```[^`]*$') { $in = 'code'; continue }
    elseif ($line -match '^\|.*(?<!\\)\| *$' -and ($in -eq 'table' -or ($in -eq '' -and $next -match '^\|( *:?-+:? *\|)+ *$')) -and
      [regex]::Count($line, '(?<!\\)\|') -eq $(if ($in -eq 'table') { $bars } else { ($bars = [regex]::Count($next, '\|')) })) { $blocks.Add($line); $in = 'table'; continue }
    else {
      if (-not ($in -eq 'text' -and $line -match '^[0-9]') -and $line -match '^( {0,3}-|[0-9]{1,9}\.) ([^ ].*)$') { $new = $true; $in = 'item'; $body = $Matches[2] }
      elseif ($line -match '^( {0,3})> ([^ ].*)$' -and ($in -ne 'quote' -or $Matches[1] -eq $indent)) { $new = $in -ne 'quote'; $in = 'quote'; $indent = $Matches[1]; $body = $Matches[2] }
      elseif ($in -eq 'table') { $else = 'put a blank line below a table' }
      elseif ($in -eq '') { $new = $true; $in = 'text'; if ($line -match '^ ') { $else = 'start a paragraph at column 1, join it to the list item above without a blank line, or put code between two lines of ``` at column 1' } }
      foreach ($form in $refused.Keys) { if (-not $why -and $body -match $form) { $why = $refused[$form] } }
      if (-not $why) { $why = $else }
    }
    if (-not $why) {
      if ($new) { $blocks.Add($body) } else { $blocks[-1] += "`n$body" }
      if ($blocks[-1] -match '(?s)^\[(\\.|[^\]\\])+\]:') { $why = 'write a link as [text](address), and no "[text]:" at the start of a block' }
    }
    if ($why) { throw "[DOC-FORM] ${Name}:${n}: $why. Found: $($line.Substring(0, [Math]::Min(80, $line.Length)))" }
  }
  if ($in -in 'code', 'front') { throw "[DOC-FORM] ${Name}:${n}: close the $in block with a line of $(if ($in -eq 'code') { '```' } else { '---' }). Found: the end of the file" }
  $blocks
}

if ($MyInvocation.InvocationName -ne '.') {
  if (-not $args) { Write-Host 'usage: check-doc-form.ps1 <file.md>...'; exit 2 }
  $bad = 0
  foreach ($file in $args) {
    try { $null = Get-DocBlock (Get-Content -LiteralPath $file -Raw -ErrorAction Stop) $file } catch { $bad++; Write-Host $_ }
  }
  if ($bad) { exit 1 }
  Write-Host "[DOC-FORM-PASS] $($args.Count) file(s)"
}
