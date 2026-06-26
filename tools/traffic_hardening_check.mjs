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

const sessionId = ` traffic-hardening-${Date.now()} `;
const noisyDetail = `  ${'用户在技术路线页反复比较展示路线，'.repeat(30)}  `;
const longSource = ` frontend-${'source'.repeat(20)} `;

const normalized = await request('/public/events', {
  method: 'POST',
  body: JSON.stringify({
    sessionId,
    eventType: ' cta-click ',
    page: '  routes   page  ',
    target: '  route_select  ',
    source: longSource,
    detail: noisyDetail
  })
});

const custom = await request('/public/events', {
  method: 'POST',
  body: JSON.stringify({
    sessionId: '   ',
    eventType: 'unsafe<script>',
    page: '   ',
    target: '   ',
    source: '   ',
    detail: '   '
  })
});

assert(normalized.sessionId === sessionId.trim(), 'sessionId should be trimmed');
assert(normalized.eventType === 'CTA_CLICK', 'eventType should normalize dash/lowercase to CTA_CLICK');
assert(normalized.page === 'routes page', 'page whitespace should be collapsed');
assert(normalized.target === 'route_select', 'target should be trimmed');
assert(normalized.source.length === 40, 'source should be truncated to 40 chars');
assert(normalized.detail.length === 240, 'detail should be truncated to 240 chars');
assert(custom.sessionId === 'anonymous', 'blank session should fallback to anonymous');
assert(custom.eventType === 'CUSTOM', 'unknown event type should fallback to CUSTOM');
assert(custom.page === 'unknown', 'blank page should fallback to unknown');
assert(custom.source === 'frontend', 'blank source should fallback to frontend');

const traffic = await request('/admin/traffic', {
  headers: {
    'X-Admin-Token': ADMIN_TOKEN
  }
});
const events = await request('/admin/traffic/events', {
  headers: {
    'X-Admin-Token': ADMIN_TOKEN
  }
});

assert(Number((traffic.byEventType || {}).CTA_CLICK || 0) >= 1, 'CTA_CLICK analytics missing');
assert(Number((traffic.byEventType || {}).CUSTOM || 0) >= 1, 'CUSTOM analytics missing');
assert(events.some((event) => event.id === normalized.id), 'normalized event missing from admin event list');
assert(events.some((event) => event.id === custom.id), 'custom event missing from admin event list');

console.log(JSON.stringify({
  ok: true,
  normalized: {
    eventType: normalized.eventType,
    page: normalized.page,
    target: normalized.target,
    sourceLength: normalized.source.length,
    detailLength: normalized.detail.length
  },
  custom: {
    sessionId: custom.sessionId,
    eventType: custom.eventType,
    page: custom.page,
    source: custom.source
  }
}, null, 2));
