param(
  [Parameter(Mandatory = $true)]
  [string]$Runner
)

$resolvedRunner = Resolve-Path -LiteralPath $Runner
Start-Process -FilePath "cmd.exe" -ArgumentList @("/c", $resolvedRunner.Path) -WindowStyle Hidden
