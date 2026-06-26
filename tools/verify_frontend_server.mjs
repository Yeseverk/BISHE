import { spawn } from 'node:child_process';
import { createConnection } from 'node:net';
import { resolve } from 'node:path';

const root = resolve(import.meta.dirname, '..');
const previewUrl = 'http://127.0.0.1:5301';
let child = null;

function isPortOpen(port) {
  return new Promise((resolvePort) => {
    const socket = createConnection({ host: '127.0.0.1', port });
    socket.setTimeout(500);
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

async function request(path, init) {
  let lastError;
  for (let attempt = 0; attempt < 20; attempt += 1) {
    try {
      const response = await fetch(`${previewUrl}${path}`, init);
      const text = await response.text();
      return { status: response.status, ok: response.ok, text };
    } catch (error) {
      lastError = error;
      await new Promise((resolveWait) => setTimeout(resolveWait, 500));
    }
  }
  throw lastError;
}

function assert(condition, message) {
  if (!condition) {
    throw new Error(message);
  }
}

if (!(await isPortOpen(5301))) {
  child = spawn(process.execPath, ['tools/serve_frontend.mjs'], {
    cwd: root,
    stdio: ['ignore', 'pipe', 'pipe'],
    windowsHide: true,
  });
}

try {
  const index = await request('/');
  const nested = await request('/projects/spring-campus-food');
  const health = await request('/api/public/health');
  const options = await request('/api/public/options');
  const event = await request('/api/public/events', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      sessionId: 'frontend-verify',
      eventType: 'PAGE_VIEW',
      page: '/verify',
      source: 'verify_frontend_server',
      target: 'smoke',
    }),
  });
  const leadPreflight = await request('/api/public/leads', {
    method: 'OPTIONS',
    headers: {
      Origin: previewUrl,
      'Access-Control-Request-Method': 'POST',
      'Access-Control-Request-Headers': 'content-type,x-idempotency-key',
    },
  });

  assert(index.ok && index.text.includes('id="root"'), 'preview index should contain React root');
  assert(nested.ok && nested.text.includes('id="root"'), 'preview should fallback SPA routes to index');
  assert(health.ok && health.text.includes('"status":"UP"'), 'preview /api health proxy should reach backend');
  assert(options.ok && options.text.includes('projectTypes'), 'preview /api options proxy should reach backend');
  assert(event.ok && event.text.includes('EVT-'), 'preview /api events proxy should create traffic event');
  assert(leadPreflight.ok && !leadPreflight.text.includes('Invalid CORS request'), 'preview proxy should not forward browser Origin to backend');

  console.log(JSON.stringify({
    ok: true,
    url: previewUrl,
    checks: {
      reactRoot: true,
      spaFallback: true,
      apiHealth: true,
      apiOptions: true,
      apiEvents: true,
      apiLeadPreflight: true,
    },
  }, null, 2));
} finally {
  if (child) {
    child.kill();
  }
}
