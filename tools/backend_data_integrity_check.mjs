const API = 'http://127.0.0.1:8088/api';
const SUPER = { 'X-Admin-Token': 'demo-admin-token' };

const response = await fetch(`${API}/admin/system-health`, {
  headers: {
    'Content-Type': 'application/json',
    ...SUPER
  }
});

const body = await response.json();

if (!response.ok || !body.ok) {
  throw new Error(body.message || 'system health request failed');
}

if (!body.requestId) {
  throw new Error('system health response missing requestId');
}

const health = body.data;
if (!health || !health.counts) {
  throw new Error('system health response missing counts');
}

if (health.status === 'CRITICAL') {
  throw new Error(`system health critical: ${(health.errors || []).join(' | ')}`);
}

for (const key of ['leads', 'quotes', 'orders', 'payments', 'refunds', 'deliverables', 'tickets', 'studentAccounts']) {
  if (typeof health.counts[key] !== 'number') {
    throw new Error(`system health count missing: ${key}`);
  }
}

console.log(JSON.stringify({
  ok: true,
  status: health.status,
  requestId: body.requestId,
  counts: health.counts,
  errors: health.errorCount,
  warnings: health.warningCount,
  warningSamples: (health.warnings || []).slice(0, 5)
}, null, 2));
