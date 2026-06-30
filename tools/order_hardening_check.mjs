import { loginAccount } from './check_helpers.mjs';

const API = 'http://127.0.0.1:8088/api';
const ADMIN = { 'X-Admin-Token': 'demo-admin-token' };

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

async function expectFailure(path, options = {}, expectedText = '') {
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
  if (!body.requestId) {
    throw new Error(`${path}: failure did not include requestId`);
  }
  if (expectedText && !String(body.message || '').includes(expectedText)) {
    throw new Error(`${path}: expected message containing ${expectedText}, got ${body.message}`);
  }
  return body;
}

const contact = `order-hardening-${Date.now()}@example.com`;
const lead = await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: '宿舍报修管理系统',
    visualStyle: '商务系统风',
    techStack: 'Spring Boot + Vue3 + Element Plus + MySQL',
    modules: ['登录注册', '用户管理', '预约/订单管理', '审核管理', '统计报表'],
    deliverables: ['源码结构说明', '数据库设计', '部署运行说明'],
    deadline: '30天内',
    budgetIntent: '标准预算',
    schoolRequirement: '验证订单中心公开查询和收款边界。',
    contact
  })
});

const quote = await request('/admin/quotes', {
  method: 'POST',
  headers: ADMIN,
  body: JSON.stringify({ leadId: lead.id, packageType: '标准答辩版' })
});

const order = await request('/admin/orders', {
  method: 'POST',
  headers: ADMIN,
  body: JSON.stringify({ leadId: lead.id, quoteId: quote.id })
});

const portal = await loginAccount({ contact, displayName: '订单硬化验证同学' });
const studentHeaders = { 'X-Student-Token': (portal.sessionToken || portal.account.token) };

const queriedBySpacedId = await request(`/public/orders/${encodeURIComponent(`  ${order.id}  `)}`, {
  headers: studentHeaders
});
if (queriedBySpacedId.id !== order.id) {
  throw new Error('public order query did not trim order id');
}

const fullPayment = await request('/admin/payments', {
  method: 'POST',
  headers: ADMIN,
  body: JSON.stringify({
    orderId: order.id,
    paymentType: 'final_payment',
    channel: 'WECHAT',
    amount: quote.totalAmount
  })
});

await request(`/admin/payments/${fullPayment.id}/simulate-paid`, {
  method: 'POST',
  headers: ADMIN
});

const paidOrder = await request(`/public/orders/${order.id}`, {
  headers: studentHeaders
});
if (Number(paidOrder.unpaidAmount) !== 0) {
  throw new Error(`full payment did not clear unpaid amount: ${paidOrder.unpaidAmount}`);
}

await expectFailure('/admin/payments', {
  method: 'POST',
  headers: ADMIN,
  body: JSON.stringify({
    orderId: order.id,
    paymentType: 'extra',
    channel: 'WECHAT',
    amount: 1
  })
}, '已无待支付金额');

console.log(JSON.stringify({
  ok: true,
  order: {
    id: paidOrder.id,
    status: paidOrder.status,
    paidAmount: paidOrder.paidAmount,
    unpaidAmount: paidOrder.unpaidAmount
  },
  payment: fullPayment.id
}, null, 2));
