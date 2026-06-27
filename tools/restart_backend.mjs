import { execFile, spawn } from 'node:child_process';
import { appendFileSync, openSync, writeSync } from 'node:fs';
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

async function pidsForPort(port) {
  if (process.platform === 'win32') {
    const { stdout } = await execFileAsync('netstat.exe', ['-ano'], { windowsHide: true });
    return [...new Set(stdout
      .split(/\r?\n/)
      .filter((item) => item.includes(`:${port}`) && item.toUpperCase().includes('LISTENING'))
      .map((line) => line.trim().split(/\s+/).at(-1))
      .filter(Boolean))];
  }

  try {
    const { stdout } = await execFileAsync('lsof', ['-ti', `tcp:${port}`], { windowsHide: true });
    return [...new Set(stdout.split(/\s+/).map((item) => item.trim()).filter(Boolean))];
  } catch {
    return [];
  }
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

async function stopPids(pids) {
  if (!pids.length) {
    return;
  }

  if (process.platform === 'win32') {
    for (const pid of pids) {
      await execFileAsync('taskkill.exe', ['/PID', pid, '/F'], { windowsHide: true });
    }
    return;
  }

  for (const pid of pids) {
    try {
      process.kill(Number(pid), 'SIGTERM');
    } catch {
      // The process may already be gone by the time we send the signal.
    }
  }

  for (let attempt = 0; attempt < 15; attempt += 1) {
    if (!await isPortOpen(8088)) {
      return;
    }
    await new Promise((resolveWait) => setTimeout(resolveWait, 1000));
  }

  for (const pid of pids) {
    try {
      process.kill(Number(pid), 'SIGKILL');
    } catch {
      // Ignore already-exited processes.
    }
  }
}

function startBackend() {
  const logPath = join(root, 'backend-restart.log');
  const stdout = openSync(logPath, 'a');
  const stderr = openSync(logPath, 'a');
  const child = spawn(process.execPath, [join(root, 'tools', 'run_backend.mjs')], {
    cwd: root,
    detached: true,
    stdio: ['ignore', stdout, stderr],
    windowsHide: true
  });
  child.unref();
  return child.pid;
}

const pids = await pidsForPort(8088);
await stopPids(pids);

const restartLogPath = join(root, 'backend-restart.log');
appendFileSync(restartLogPath, `\n[${new Date().toISOString()}] restarting backend killedPids=${pids.join(',')}\n`, 'utf8');
const startedPid = startBackend();

let result = null;
for (let attempt = 0; attempt < 90; attempt += 1) {
  const healthCheck = await health();
  if (healthCheck.ok) {
    result = {
      ok: true,
      killedPids: pids,
      startedPid,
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
  result = {
    ok: false,
    killedPids: pids,
    startedPid,
    message: 'backend health did not become UP within 90s'
  };
}

writeJson(result, result.ok ? process.stdout : process.stderr);
if (!result.ok) {
  process.exitCode = 1;
}
