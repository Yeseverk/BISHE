import { execFileSync } from 'node:child_process';

const ports = [5301, 8088];

for (const port of ports) {
  const script = `
$connections = Get-NetTCPConnection -LocalPort ${port} -ErrorAction SilentlyContinue
$pids = $connections | Select-Object -ExpandProperty OwningProcess -Unique
foreach ($pidValue in $pids) {
  if ($pidValue -and $pidValue -ne $PID) {
    Stop-Process -Id $pidValue -Force -ErrorAction SilentlyContinue
    Write-Output "stopped ${port}:$pidValue"
  }
}
`;
  try {
    const output = execFileSync('powershell.exe', ['-NoProfile', '-Command', script], {
      encoding: 'utf8',
      windowsHide: true,
    });
    if (output.trim()) {
      process.stdout.write(output);
    }
  } catch (error) {
    process.stderr.write(`failed to stop port ${port}: ${error.message}\n`);
  }
}
