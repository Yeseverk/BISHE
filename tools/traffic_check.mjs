const API = 'http://127.0.0.1:8088/api';
const ADMIN_TOKEN = 'demo-admin-token';

async function request(path, options = {}) {
  const response = await fetch(`${API}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers || {})
    }
  });
  const body = await response.json();
  if (!response.ok || !body.ok) {
    throw new Error(`${path}: ${body.message || response.statusText}`);
  }
  return body.data;
}

function assert(condition, message) {
  if (!condition) {
    throw new Error(message);
  }
}

const sessionId = `traffic-check-${Date.now()}`;
const events = [
  { eventType: 'PAGE_VIEW', page: 'home', target: 'initial_load', detail: 'traffic check home' },
  { eventType: 'PAGE_VIEW', page: 'studio', target: 'navigate', detail: 'traffic check studio' },
  { eventType: 'CTA_CLICK', page: 'home', target: 'package_plan', detail: '增强展示版' },
  { eventType: 'CTA_CLICK', page: 'studio', target: 'submit_lead', detail: '方案评估提交' }
];

for (const event of events) {
  await request('/public/events', {
    method: 'POST',
    body: JSON.stringify({
      sessionId,
      source: 'traffic-check',
      ...event
    })
  });
}

const traffic = await request('/admin/traffic', {
  headers: {
    'X-Admin-Token': ADMIN_TOKEN
  }
});

assert(Number(traffic.totalEvents || 0) >= events.length, 'traffic totalEvents did not increase');
assert(Number(traffic.pageViews || 0) >= 2, 'traffic pageViews missing');
assert(Number(traffic.ctaClicks || 0) >= 2, 'traffic ctaClicks missing');
assert(Number(traffic.uniqueSessions || 0) >= 1, 'traffic uniqueSessions missing');
assert(Number((traffic.byPage || {}).home || 0) >= 1, 'traffic byPage.home missing');
assert(Number((traffic.byTarget || {}).package_plan || 0) >= 1, 'traffic byTarget.package_plan missing');
assert(Array.isArray(traffic.recent) && traffic.recent.length > 0, 'traffic recent events missing');

console.log(JSON.stringify({
  ok: true,
  sessionId,
  metrics: {
    totalEvents: traffic.totalEvents,
    pageViews: traffic.pageViews,
    ctaClicks: traffic.ctaClicks,
    uniqueSessions: traffic.uniqueSessions
  },
  topPages: Object.entries(traffic.byPage || {}).slice(0, 3),
  topTargets: Object.entries(traffic.byTarget || {}).slice(0, 3)
}, null, 2));
