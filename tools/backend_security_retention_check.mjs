const API = 'http://127.0.0.1:8088/api';
const SUPER = { 'X-Admin-Token': 'demo-admin-token' };

function assert(condition, message) {
  if (!condition) {
    throw new Error(message);
  }
}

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
  return { response, body };
}

const health = await request('/public/health', {
  headers: { 'X-Request-Id': 'SECURITY-RETENTION-CHECK' }
});

assert(health.response.headers.get('x-request-id') === 'SECURITY-RETENTION-CHECK', 'health should echo request id header');
assert(health.response.headers.get('x-content-type-options') === 'nosniff', 'missing X-Content-Type-Options');
assert(health.response.headers.get('x-frame-options') === 'DENY', 'missing X-Frame-Options');
assert(health.response.headers.get('referrer-policy') === 'no-referrer', 'missing Referrer-Policy');
assert(String(health.response.headers.get('permissions-policy') || '').includes('camera=()'), 'missing Permissions-Policy');
assert(String(health.response.headers.get('cache-control') || '').includes('no-store'), 'missing no-store cache policy');

const oversizedResponse = await fetch(`${API}/public/events`, {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'X-Request-Id': 'OVERSIZED-CHECK'
  },
  body: JSON.stringify({
    eventType: 'PAGE_VIEW',
    page: 'x'.repeat(1_100_000)
  })
});
const oversizedBody = await oversizedResponse.json();
assert(oversizedResponse.status === 413, `oversized request should be rejected with 413, got ${oversizedResponse.status}`);
assert(oversizedBody.requestId === 'OVERSIZED-CHECK', 'oversized rejection should include requestId');
assert(oversizedBody.ok === false, 'oversized rejection should use API error envelope');

const suffix = Date.now();
await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: '宿舍报修管理系统',
    visualStyle: '商务系统风',
    techStack: 'Spring Boot + Thymeleaf + MySQL',
    modules: ['登录注册', '用户管理', '预约/订单管理', '审核管理'],
    deliverables: ['源码结构说明', '数据库设计', '部署运行说明'],
    deadline: '30天内',
    budgetIntent: '标准服务预算',
    schoolRequirement: '安全与留存检查使用的标准线索，验证日志和通知保留上限。',
    contact: `security-retention-${suffix}`
  })
});

const logs = (await request('/admin/logs', { headers: SUPER })).body.data;
const notifications = (await request('/admin/notifications', { headers: SUPER })).body.data;
assert(logs.length <= 1000, `audit logs should be retained at or below 1000, got ${logs.length}`);
assert(notifications.length <= 1000, `notifications should be retained at or below 1000, got ${notifications.length}`);

console.log(JSON.stringify({
  ok: true,
  headers: {
    requestId: health.response.headers.get('x-request-id'),
    contentTypeOptions: health.response.headers.get('x-content-type-options'),
    frameOptions: health.response.headers.get('x-frame-options'),
    referrerPolicy: health.response.headers.get('referrer-policy')
  },
  oversized: {
    status: oversizedResponse.status,
    requestId: oversizedBody.requestId
  },
  retention: {
    logs: logs.length,
    notifications: notifications.length
  }
}, null, 2));
