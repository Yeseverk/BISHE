const API = 'http://127.0.0.1:8088/api';
const SUPER = { 'X-Admin-Token': 'demo-admin-token' };
const CS = { 'X-Admin-Token': 'demo-cs-token' };
const PM = { 'X-Admin-Token': 'demo-pm-token' };
const DEV = { 'X-Admin-Token': 'demo-dev-token' };
const FINANCE = { 'X-Admin-Token': 'demo-finance-token' };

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

async function expectFailure(path, options = {}, expectedStatus, expectedText = '') {
  const response = await fetch(`${API}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers || {})
    }
  });
  const body = await response.json();
  if (response.ok && body.ok) {
    throw new Error(`${path}: expected failure but request succeeded`);
  }
  if (expectedStatus && response.status !== expectedStatus) {
    throw new Error(`${path}: expected ${expectedStatus}, got ${response.status}`);
  }
  if (!body.requestId) {
    throw new Error(`${path}: failure response missing requestId`);
  }
  if (expectedText && !String(body.message || '').includes(expectedText)) {
    throw new Error(`${path}: expected message containing ${expectedText}, got ${body.message}`);
  }
  return { response, body };
}

const suffix = Date.now();
const users = (await request('/admin/users', { headers: SUPER })).body.data;
assert(users.some((user) => user.role === 'DEVELOPER'), 'developer role should be seeded');
assert(users.every((user) => !Object.hasOwn(user, 'token')), 'admin users should not expose raw token');
assert(users.every((user) => !Object.hasOwn(user, 'tokenHash')), 'admin users should not expose token hash');

const csSession = (await request('/admin/session', { headers: CS })).body.data;
assert(csSession.user.permissions.includes('quote:write'), 'customer service should be allowed to quote leads');

const contact = `access-control-${suffix}`;
const lead = (await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: '校园资料管理系统',
    visualStyle: '商务系统风',
    techStack: 'Spring Boot + Vue3 + Element Plus + MySQL',
    modules: ['登录注册', '用户管理', '资料管理', '审核管理'],
    deliverables: ['源码结构说明', '数据库设计', '部署运行说明'],
    deadline: '30天内',
    budgetIntent: '标准服务预算',
    schoolRequirement: '访问控制契约检查使用的标准需求。',
    contact
  })
})).body.data;

const quote = (await request('/admin/quotes', {
  method: 'POST',
  headers: CS,
  body: JSON.stringify({ leadId: lead.id, packageType: '标准答辩版' })
})).body.data;

const order = (await request('/admin/orders', {
  method: 'POST',
  headers: PM,
  body: JSON.stringify({ leadId: lead.id, quoteId: quote.id })
})).body.data;

await expectFailure('/admin/payments', {
  method: 'POST',
  headers: CS,
  body: JSON.stringify({
    orderId: order.id,
    paymentType: 'deposit',
    channel: 'WECHAT',
    amount: quote.depositAmount
  })
}, 403);

await request('/admin/payments', {
  method: 'POST',
  headers: FINANCE,
  body: JSON.stringify({
    orderId: order.id,
    paymentType: 'deposit',
    channel: 'WECHAT',
    amount: quote.depositAmount
  })
});

await request('/admin/orders', { headers: DEV });
await expectFailure('/admin/orders', {
  method: 'POST',
  headers: DEV,
  body: JSON.stringify({ leadId: lead.id, quoteId: quote.id })
}, 403);

const portal = (await request('/public/accounts/login', {
  method: 'POST',
  body: JSON.stringify({ contact, displayName: '访问控制验证同学' })
})).body.data;
const studentHeaders = { 'X-Student-Token': portal.account.token };

const otherPortal = (await request('/public/accounts/login', {
  method: 'POST',
  body: JSON.stringify({ contact: `other-${suffix}`, displayName: '无权账户' })
})).body.data;

await expectFailure(`/public/orders/${order.id}/files`, {}, 401, '账户令牌');
await expectFailure(`/public/orders/${order.id}/files`, {
  headers: { 'X-Student-Token': otherPortal.account.token }
}, 403, '无权');

const publicUpload = (await request(`/public/orders/${order.id}/files`, {
  method: 'POST',
  headers: studentHeaders,
  body: JSON.stringify({
    fileName: '任务书要求.pdf',
    fileType: 'requirement',
    stage: '用户资料'
  })
})).body.data;

await expectFailure(`/public/orders/${order.id}/files`, {
  method: 'POST',
  headers: studentHeaders,
  body: JSON.stringify({
    fileName: '../secret.pdf',
    fileType: 'requirement',
    stage: '用户资料'
  })
}, 400, '文件名');

await expectFailure(`/public/orders/${order.id}/files`, {
  method: 'POST',
  headers: studentHeaders,
  body: JSON.stringify({
    fileName: 'danger.exe',
    fileType: 'requirement',
    stage: '用户资料'
  })
}, 400, '文件类型');

const ticket = (await request(`/public/orders/${order.id}/tickets`, {
  method: 'POST',
  headers: studentHeaders,
  body: JSON.stringify({
    category: '运行问题',
    title: '访问控制验证工单',
    content: '只有订单归属账户可以创建该工单。',
    priority: 'HIGH'
  })
})).body.data;

console.log(JSON.stringify({
  ok: true,
  roles: users.map((user) => user.role),
  lead: lead.id,
  quote: quote.id,
  order: order.id,
  publicUpload: publicUpload.id,
  ticket: ticket.id
}, null, 2));
