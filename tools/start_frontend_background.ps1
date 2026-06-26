$ErrorActionPreference = "Stop"

$Root = Resolve-Path (Join-Path $PSScriptRoot "..")
$Node = (Get-Command node).Source
$Script = Join-Path $Root "tools\serve_frontend.mjs"
$info = New-Object System.Diagnostics.ProcessStartInfo
$info.FileName = $Node
$info.Arguments = "`"$Script`""
$info.WorkingDirectory = $Root
$info.UseShellExecute = $true
$info.WindowStyle = [System.Diagnostics.ProcessWindowStyle]::Hidden

$process = [System.Diagnostics.Process]::Start($info)

for ($i = 0; $i -lt 30; $i++) {
  try {
    $client = New-Object System.Net.Sockets.TcpClient
    $client.Connect("127.0.0.1", 5200)
    $client.Close()
    Write-Output "frontend started: http://127.0.0.1:5200 pid=$($process.Id)"
    exit 0
  } catch {
    Start-Sleep -Seconds 1
  }
}

Write-Output "frontend failed to open port 5200 pid=$($process.Id)"
exit 1
