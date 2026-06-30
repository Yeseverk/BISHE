import { LOCAL_PAYMENT_CALLBACK_SECRET, loginAccount, paymentCallbackSignature } from './check_helpers.mjs';

const API = 'http://127.0.0.1:8088/api';
const ADMIN_TOKEN = 'demo-admin-token';
const CALLBACK_SECRET = LOCAL_PAYMENT_CALLBACK_SECRET;
const headers = { 'X-Admin-Token': ADMIN_TOKEN };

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

const contact = `payment-hardening-${Date.now()}@example.com`;

const lead = await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: '图书借阅管理系统',
    visualStyle: '商务系统风',
    techStack: 'Spring Boot + Vue3 + Element Plus + MySQL',
    modules: ['登录注册', '用户管理', '角色权限', '预约/订单管理', '统计报表'],
    deliverables: ['源码结构说明', '数据库设计', '部署运行说明'],
    deadline: '30天内',
    budgetIntent: '标准预算',
    schoolRequirement: '需要本地运行、页面高级、能讲清借阅流程和数据库设计。',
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

await expectFailure('/admin/payments', {
  method: 'POST',
  headers,
  body: JSON.stringify({
    orderId: order.id,
    paymentType: 'deposit',
    channel: 'WECHAT',
    amount: Number(quote.totalAmount) + 100
  })
}, '不能超过');

await expectFailure('/admin/payments', {
  method: 'POST',
  headers,
  body: JSON.stringify({
    orderId: order.id,
    paymentType: 'bad_type',
    channel: 'WECHAT',
    amount: quote.depositAmount
  })
}, '支付类型无效');

const payment = await request('/admin/payments', {
  method: 'POST',
  headers,
  body: JSON.stringify({
    orderId: `  ${order.id}  `,
    paymentType: 'deposit',
    channel: 'wechat',
    amount: quote.depositAmount
  })
});

if (payment.orderId !== order.id || payment.channel !== 'WECHAT' || payment.paymentType !== 'deposit') {
  throw new Error('payment normalization failed');
}

const badAmountTransactionNo = `WX-BAD-AMOUNT-${Date.now()}`;
const badAmountValue = 'not-a-number';
await expectFailure('/public/payments/callback', {
  method: 'POST',
  body: JSON.stringify({
    paymentId: payment.id,
    transactionNo: badAmountTransactionNo,
    amount: badAmountValue,
    signature: paymentCallbackSignature({
      paymentId: payment.id,
      transactionNo: badAmountTransactionNo,
      amount: badAmountValue,
      secret: CALLBACK_SECRET
    })
  })
}, '金额格式');

await expectFailure('/admin/refunds', {
  method: 'POST',
  headers,
  body: JSON.stringify({
    paymentId: payment.id,
    orderId: order.id,
    requestAmount: '-1',
    reason: '负数退款应被拒绝'
  })
}, '退款金额');

const portal = await loginAccount({ contact, displayName: '支付硬化验证同学' });

const ticket = await request(`/public/orders/${order.id}/tickets`, {
  method: 'POST',
  headers: { 'X-Student-Token': (portal.sessionToken || portal.account.token) },
  body: JSON.stringify({
    category: '运行问题',
    title: '需要确认演示流程',
    content: '验证售后工单硬化。',
    priority: 'urgent'
  })
});

if (ticket.priority !== 'URGENT') {
  throw new Error(`ticket priority was not normalized: ${ticket.priority}`);
}

await expectFailure(`/admin/tickets/${ticket.id}/handle`, {
  method: 'POST',
  headers,
  body: JSON.stringify({
    status: 'BAD_STATUS',
    handler: '客服',
    resolution: '无效状态应被拒绝'
  })
}, '状态无效');

console.log(JSON.stringify({
  ok: true,
  order: order.id,
  payment: {
    id: payment.id,
    orderId: payment.orderId,
    channel: payment.channel,
    amount: payment.amount
  },
  ticket: {
    id: ticket.id,
    priority: ticket.priority
  }
}, null, 2));
