import { execFile } from 'node:child_process';
import { promisify } from 'node:util';

const execFileAsync = promisify(execFile);

async function pidForPort(port) {
  const { stdout } = await execFileAsync('netstat.exe', ['-ano'], { windowsHide: true });
  return stdout
    .split(/\r?\n/)
    .filter((line) => line.includes(`:${port}`) && line.toUpperCase().includes('LISTENING'))
    .map((line) => line.trim().split(/\s+/).pop())
    .filter(Boolean);
}

const pids = [...new Set(await pidForPort(5301))];

for (const pid of pids) {
  try {
    await execFileAsync('taskkill.exe', ['/PID', pid, '/F'], { windowsHide: true });
  } catch {
    // Best effort: a missing or protected process should not break verification.
  }
}

console.log(JSON.stringify({ ok: true, stopped: pids }, null, 2));
