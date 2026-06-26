import { execFile } from 'node:child_process';
import { appendFileSync, writeSync } from 'node:fs';
import { promisify } from 'node:util';
import { createConnection } from 'node:net';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const execFileAsync = promisify(execFile);
const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const backendUrl = 'http://127.0.0.1:8088';
const healthUrl = `${backendUrl}/api/public/health`;

function isPortOpen(port) {
  return new Promise((resolvePort) => {
    const socket = createConnection({ host: '127.0.0.1', port });
    socket.setTimeout(800);
    socket.on('connect', () => {
      socket.destroy();
      resolvePort(true);
    });
    socket.on('timeout', () => {
      socket.destroy();
      resolvePort(false);
    });
    socket.on('error', () => resolvePort(false));
  });
}

async function pidForPort(port) {
  const { stdout } = await execFileAsync('netstat.exe', ['-ano'], { windowsHide: true });
  const line = stdout
    .split(/\r?\n/)
    .find((item) => item.includes(`:${port}`) && item.toUpperCase().includes('LISTENING'));
  if (!line) {
    return null;
  }
  const parts = line.trim().split(/\s+/);
  return parts[parts.length - 1] || null;
}

async function health() {
  try {
    const response = await fetch(healthUrl, {
      headers: { 'X-Request-Id': `RESTART-${Date.now()}` }
    });
    const body = await response.json();
    return {
      ok: response.ok && body?.ok === true && body?.data?.status === 'UP',
      status: response.status,
      body
    };
  } catch (error) {
    return {
      ok: false,
      error: error.message
    };
  }
}

function writeJson(payload, stream = process.stdout) {
  writeSync(stream === process.stderr ? 2 : 1, `${JSON.stringify(payload, null, 2)}\n`);
}

const pid = await pidForPort(8088);
if (pid) {
  await execFileAsync('taskkill.exe', ['/PID', pid, '/F'], { windowsHide: true });
  for (let attempt = 0; attempt < 15; attempt += 1) {
    if (!await isPortOpen(8088)) {
      break;
    }
    await new Promise((resolveWait) => setTimeout(resolveWait, 1000));
  }
}

const restartLogPath = join(root, 'backend-restart.log');
appendFileSync(restartLogPath, `\n[${new Date().toISOString()}] restarting backend killedPid=${pid || ''}\n`, 'utf8');
await execFileAsync('powershell.exe', [
  '-NoProfile',
  '-ExecutionPolicy',
  'Bypass',
  '-File',
  join(root, 'tools', 'start_backend.ps1'),
  join(root, 'tools', 'run_backend.cmd')
], { windowsHide: true });

let result = null;
for (let attempt = 0; attempt < 90; attempt += 1) {
  const healthCheck = await health();
  if (healthCheck.ok) {
    result = {
      ok: true,
      killedPid: pid,
      backend: backendUrl,
      health: healthCheck.body.data,
      attempts: attempt + 1
    };
    break;
  }
  if (attempt > 10 && await isPortOpen(8088)) {
    appendFileSync(restartLogPath, `[${new Date().toISOString()}] port open but health is not UP yet\n`, 'utf8');
  }
  await new Promise((resolveWait) => setTimeout(resolveWait, 1000));
}

if (!result) {
  result = { ok: false, killedPid: pid, message: 'backend health did not become UP within 90s' };
}

writeJson(result, result.ok ? process.stdout : process.stderr);
if (!result.ok) {
  process.exitCode = 1;
}
