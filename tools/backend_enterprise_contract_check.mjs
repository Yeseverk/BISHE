import { loginAccount, paymentCallbackSignature } from './check_helpers.mjs';

const API = 'http://127.0.0.1:8088/api';
const SUPER = { 'X-Admin-Token': 'demo-admin-token' };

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
  return { body, response };
}

async function requestFailure(path, options = {}) {
  const response = await fetch(`${API}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers || {})
    }
  });
  const body = await response.json();
  if (response.ok || body.ok) {
    throw new Error(`${path}: request unexpectedly succeeded`);
  }
  if (!body.requestId) {
    throw new Error(`${path}: failure response missing requestId`);
  }
  return { body, response };
}

function assert(condition, message) {
  if (!condition) {
    throw new Error(message);
  }
}

const suffix = Date.now();

const optionsCheck = await request('/public/options', {
  headers: { 'X-Request-Id': `BACKEND-CONTRACT-${suffix}` }
});
assert(optionsCheck.body.requestId === `BACKEND-CONTRACT-${suffix}`, 'success response should echo requestId');
assert(optionsCheck.response.headers.get('x-request-id') === `BACKEND-CONTRACT-${suffix}`, 'response header should expose requestId');

const publicHealth = (await request('/public/health')).body.data;
assert(publicHealth.status === 'UP', 'public health endpoint should report UP');

const session = (await request('/admin/session', { headers: SUPER })).body.data;
assert(session.user && !Object.hasOwn(session.user, 'token'), 'admin session should not expose raw token');
assert(session.user && !Object.hasOwn(session.user, 'tokenHash'), 'admin session should not expose token hash');

const users = (await request('/admin/users', { headers: SUPER })).body.data;
assert(Array.isArray(users) && users.length > 0, 'admin users should return sanitized users');
assert(users.every((user) => !Object.hasOwn(user, 'token')), 'admin users should not expose raw tokens');
assert(users.every((user) => !Object.hasOwn(user, 'tokenHash')), 'admin users should not expose token hashes');

const unauthorized = await requestFailure('/admin/users');
assert(unauthorized.response.status === 401, 'missing admin token should return 401');

const forbidden = await requestFailure('/admin/quote-rules', {
  method: 'POST',
  headers: { 'X-Admin-Token': 'demo-cs-token' },
  body: JSON.stringify({
    id: `RULE-FORBIDDEN-${suffix}`,
    ruleType: 'STYLE',
    matchKeyword: '权限检查',
    label: '权限检查',
    amount: '1'
  })
});
assert(forbidden.response.status === 403, 'role permission denial should return 403');

const contact = `backend-contract-${suffix}@example.com`;
const lead = (await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: '校园跑腿服务平台',
    visualStyle: '商务系统风',
    techStack: 'Spring Boot + Thymeleaf + MySQL',
    modules: ['登录注册', '用户管理', '预约/订单管理', '统计报表'],
    deliverables: ['源码结构说明', '数据库设计', '部署运行说明'],
    deadline: '30天内',
    budgetIntent: '标准服务预算',
    schoolRequirement: '后端契约检查使用的标准需求，要求接口、订单、支付和售后流程可追踪。',
    contact
  })
})).body.data;

const accountPortal = await loginAccount({ contact, displayName: '后端契约账户' });
const accountToken = (accountPortal.sessionToken || accountPortal.account.token);
const headerPortal = (await request('/public/accounts/me', {
  headers: { 'X-Student-Token': accountToken }
})).body.data;
assert(headerPortal.account.id === accountPortal.account.id, 'student account header token should resolve portal');

const quote = (await request('/admin/quotes', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({ leadId: lead.id, packageType: '标准答辩版' })
})).body.data;

const order = (await request('/admin/orders', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({ leadId: lead.id, quoteId: quote.id })
})).body.data;

const duplicateOrder = (await request('/admin/orders', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({ leadId: lead.id, quoteId: quote.id })
})).body.data;
assert(duplicateOrder.id === order.id, 'duplicate order create should return existing order');

const firstPaymentPayload = {
  orderId: order.id,
  paymentType: 'deposit',
  channel: 'MOCK',
  amount: 100,
  clientRequestId: `PAY-IDEM-${suffix}`
};
const firstPayment = (await request('/admin/payments', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify(firstPaymentPayload)
})).body.data;
const samePayment = (await request('/admin/payments', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify(firstPaymentPayload)
})).body.data;
assert(firstPayment.id === samePayment.id, 'payment clientRequestId should be idempotent');

const transactionNo = `TX-BACKEND-${suffix}`;
const firstPaymentCallbackAmount = '100.00';
const paidPayment = (await request('/public/payments/callback', {
  method: 'POST',
  body: JSON.stringify({
    paymentId: firstPayment.id,
    transactionNo,
    amount: firstPaymentCallbackAmount,
    signature: paymentCallbackSignature({
      paymentId: firstPayment.id,
      transactionNo,
      amount: firstPaymentCallbackAmount
    })
  })
})).body.data;
assert(paidPayment.status === 'PAID', 'payment callback should mark payment paid');

const duplicateCallback = (await request('/public/payments/callback', {
  method: 'POST',
  body: JSON.stringify({
    paymentId: firstPayment.id,
    transactionNo,
    amount: firstPaymentCallbackAmount,
    signature: paymentCallbackSignature({
      paymentId: firstPayment.id,
      transactionNo,
      amount: firstPaymentCallbackAmount
    })
  })
})).body.data;
assert(duplicateCallback.id === firstPayment.id && duplicateCallback.status === 'PAID', 'duplicate callback should be idempotent');

const secondPayment = (await request('/admin/payments', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    orderId: order.id,
    paymentType: 'extra',
    channel: 'MOCK',
    amount: 50,
    clientRequestId: `PAY-IDEM-SECOND-${suffix}`
  })
})).body.data;

const secondPaymentCallbackAmount = '50.00';
await requestFailure('/public/payments/callback', {
  method: 'POST',
  body: JSON.stringify({
    paymentId: secondPayment.id,
    transactionNo,
    amount: secondPaymentCallbackAmount,
    signature: paymentCallbackSignature({
      paymentId: secondPayment.id,
      transactionNo,
      amount: secondPaymentCallbackAmount
    })
  })
});

await requestFailure('/admin/refunds', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    paymentId: secondPayment.id,
    orderId: order.id,
    requestAmount: '10',
    reason: '未支付支付单退款拦截'
  })
});

const refund = (await request('/admin/refunds', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    paymentId: firstPayment.id,
    orderId: order.id,
    requestAmount: '50',
    reason: '后端契约检查退款申请'
  })
})).body.data;
assert(refund.status === 'PENDING_REVIEW', 'paid payment refund should enter review status');

const logs = (await request('/admin/logs', { headers: SUPER })).body.data;
const paymentLog = logs.find((log) => log.targetId === firstPayment.id && log.action === 'CREATE_PAYMENT');
assert(paymentLog && paymentLog.actor === session.user.name, 'admin-triggered payment audit log should use current admin actor');

await requestFailure('/admin/refunds', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    paymentId: firstPayment.id,
    orderId: order.id,
    requestAmount: 'bad-money',
    reason: '金额格式错误检查'
  })
});

console.log(JSON.stringify({
  ok: true,
  requestId: optionsCheck.body.requestId,
  lead: lead.id,
  account: accountPortal.account.id,
  order: order.id,
  quote: quote.id,
  payment: firstPayment.id,
  secondPayment: secondPayment.id,
  refund: refund.id
}, null, 2));
