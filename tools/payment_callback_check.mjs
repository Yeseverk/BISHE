import { LOCAL_PAYMENT_CALLBACK_SECRET, loginAccount, paymentCallbackSignature } from './check_helpers.mjs';

const API = 'http://127.0.0.1:8088/api';
const ADMIN_TOKEN = 'demo-admin-token';
const CALLBACK_SECRET = LOCAL_PAYMENT_CALLBACK_SECRET;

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

async function requestExpectFailure(path, options = {}) {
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
  return body.message || response.statusText;
}

const headers = { 'X-Admin-Token': ADMIN_TOKEN };

const contact = `callback-demo-${Date.now()}@example.com`;
const lead = await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: '在线考试管理系统',
    visualStyle: '商务系统风',
    techStack: 'Spring Boot + Thymeleaf + MySQL',
    modules: ['登录注册', '题库管理', '在线考试', '自动判分', '成绩分析'],
    deliverables: ['源码结构说明', '数据库设计', '部署运行说明'],
    deadline: '30天内',
    budgetIntent: '标准预算',
    schoolRequirement: '需要能本地运行并讲清楚题库、考试和成绩流程。',
    contact
  })
});

const quote = await request('/admin/quotes', {
  method: 'POST',
  headers,
  body: JSON.stringify({ leadId: lead.id, packageType: '标准答辩版' })
});

const order = await request('/admin/orders', {
  method: 'POST',
  headers,
  body: JSON.stringify({ leadId: lead.id, quoteId: quote.id })
});

const payment = await request('/admin/payments', {
  method: 'POST',
  headers,
  body: JSON.stringify({
    orderId: order.id,
    paymentType: 'deposit',
    channel: 'WECHAT',
    amount: quote.depositAmount
  })
});

const callbackTransactionNo = `WX-CALLBACK-${Date.now()}`;
const callbackAmount = String(quote.depositAmount);
const callbackPayload = {
  paymentId: payment.id,
  transactionNo: callbackTransactionNo,
  amount: callbackAmount,
  signature: paymentCallbackSignature({
    paymentId: payment.id,
    transactionNo: callbackTransactionNo,
    amount: callbackAmount,
    secret: CALLBACK_SECRET
  })
};

const first = await request('/public/payments/callback', {
  method: 'POST',
  body: JSON.stringify(callbackPayload)
});

const portal = await loginAccount({ contact, displayName: '支付回调验证同学' });
const studentHeaders = { 'X-Student-Token': (portal.sessionToken || portal.account.token) };
const afterFirst = await request(`/public/orders/${order.id}`, {
  headers: studentHeaders
});

const second = await request('/public/payments/callback', {
  method: 'POST',
  body: JSON.stringify(callbackPayload)
});

const afterSecond = await request(`/public/orders/${order.id}`, {
  headers: studentHeaders
});

const badSignatureMessage = await requestExpectFailure('/public/payments/callback', {
  method: 'POST',
  body: JSON.stringify({
    ...callbackPayload,
    paymentId: payment.id,
    transactionNo: `WX-BAD-${Date.now()}`,
    signature: 'bad-signature'
  })
});

if (String(afterFirst.paidAmount) !== String(afterSecond.paidAmount)) {
  throw new Error(`duplicate callback changed paid amount: ${afterFirst.paidAmount} -> ${afterSecond.paidAmount}`);
}

if (first.status !== 'PAID' || second.status !== 'PAID') {
  throw new Error('payment callback did not mark payment as paid');
}

console.log(JSON.stringify({
  ok: true,
  payment: payment.id,
  transactionNo: second.transactionNo,
  paidAfterFirst: afterFirst.paidAmount,
  paidAfterSecond: afterSecond.paidAmount,
  unpaidAfterSecond: afterSecond.unpaidAmount,
  badSignatureMessage
}, null, 2));
