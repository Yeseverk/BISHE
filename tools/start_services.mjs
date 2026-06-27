import { createConnection } from 'node:net';
import { openSync, writeSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { spawn } from 'node:child_process';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');

function isPortOpen(port) {
  return new Promise((resolvePort) => {
    const socket = createConnection({ host: '127.0.0.1', port });
    socket.setTimeout(900);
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

function startProcess(label, cwd, command, args, logFile) {
  const logPath = join(root, logFile);
  const stdout = openSync(logPath, 'a');
  const stderr = openSync(logPath, 'a');
  writeSync(stdout, `\n\n[${new Date().toISOString()}] starting ${label}\n`);
  const child = spawn(command, args, {
    cwd,
    detached: true,
    stdio: ['ignore', stdout, stderr],
    windowsHide: true
  });
  child.unref();
  return child.pid;
}

async function waitForPort(port, label) {
  for (let attempt = 0; attempt < 30; attempt += 1) {
    if (await isPortOpen(port)) {
      return true;
    }
    await new Promise((resolveWait) => setTimeout(resolveWait, 1000));
  }
  throw new Error(`${label} did not open port ${port} within 30s`);
}

const backendOpen = await isPortOpen(8088);
const frontendOpen = await isPortOpen(5301);

let backendPid = 'already-running';
let frontendPid = 'already-running';

if (!backendOpen) {
  backendPid = startProcess(
    'backend',
    root,
    process.execPath,
    [join(root, 'tools', 'run_backend.mjs')],
    'backend.log'
  );
}

if (!frontendOpen) {
  frontendPid = startProcess(
    'frontend',
    root,
    process.execPath,
    [join(root, 'tools', 'serve_frontend.mjs')],
    'frontend.log'
  );
}

await waitForPort(8088, 'backend');
await waitForPort(5301, 'frontend');

console.log(JSON.stringify({
  ok: true,
  backend: { url: 'http://127.0.0.1:8088', pid: backendPid },
  frontend: { url: 'http://127.0.0.1:5301', pid: frontendPid }
}, null, 2));
