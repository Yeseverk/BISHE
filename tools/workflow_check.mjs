import { loginAccount } from './check_helpers.mjs';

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

const contact = `workflow-${Date.now()}@example.com`;
const lead = await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: '校园二手交易平台',
    visualStyle: '暗色高级风',
    techStack: 'Spring Boot + Vue3 + Element Plus + MySQL',
    modules: ['登录注册', '用户管理', '信息发布', '预约/订单管理', '统计报表'],
    deliverables: ['源码结构说明', '数据库设计', '部署运行说明', '答辩演示梳理'],
    deadline: '30天内',
    budgetIntent: '希望做得精致一点',
    schoolRequirement: '老师要求能本地运行，答辩时需要页面展示和数据库设计说明。',
    contact
  })
});

const adminHeaders = { 'X-Admin-Token': ADMIN_TOKEN };

const quote = await request('/admin/quotes', {
  method: 'POST',
  headers: adminHeaders,
  body: JSON.stringify({
    leadId: lead.id,
    packageType: '增强展示版'
  })
});

const order = await request('/admin/orders', {
  method: 'POST',
  headers: adminHeaders,
  body: JSON.stringify({
    leadId: lead.id,
    quoteId: quote.id
  })
});

const payment = await request('/admin/payments', {
  method: 'POST',
  headers: adminHeaders,
  body: JSON.stringify({
    orderId: order.id,
    paymentType: 'deposit',
    channel: 'WECHAT',
    amount: quote.depositAmount
  })
});

const paid = await request(`/admin/payments/${payment.id}/simulate-paid`, {
  method: 'POST',
  headers: adminHeaders
});

const portal = await loginAccount({ contact, displayName: '工作流验证同学' });
const publicOrder = await request(`/public/orders/${order.id}`, {
  headers: { 'X-Student-Token': (portal.sessionToken || portal.account.token) }
});

console.log(JSON.stringify({
  ok: true,
  lead: {
    id: lead.id,
    title: lead.title,
    status: lead.status
  },
  quote: {
    id: quote.id,
    packageType: quote.packageType,
    totalAmount: quote.totalAmount,
    depositAmount: quote.depositAmount
  },
  order: {
    id: publicOrder.id,
    status: publicOrder.status,
    paidAmount: publicOrder.paidAmount,
    unpaidAmount: publicOrder.unpaidAmount
  },
  payment: {
    id: paid.id,
    status: paid.status,
    transactionNo: paid.transactionNo
  }
}, null, 2));
