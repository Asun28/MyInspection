function Get-DocBlock([string]$Text, [string]$Name = 'text') { $Text -split '\r\n|\r|\n' }
if ($MyInvocation.InvocationName -ne '.') { Write-Host "[DOC-FORM-PASS] $($args.Count) file(s)" }
