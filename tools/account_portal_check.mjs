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

const contact = `student-${Date.now()}@example.com`;

const lead = await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: '学生成绩分析平台',
    visualStyle: '暗色高级风',
    techStack: 'Spring Boot + Vue3 + Element Plus + MySQL',
    modules: ['登录注册', '用户管理', '角色权限', '统计报表', '导入导出'],
    deliverables: ['源码结构说明', '数据库设计', '接口说明', '部署运行说明'],
    deadline: '30天内',
    budgetIntent: '希望做得精致一点',
    schoolRequirement: '希望页面高级一些，账户中心能看到需求、订单、付款和交付进度。',
    contact
  })
});

const quote = await request('/admin/quotes', {
  method: 'POST',
  headers: ADMIN,
  body: JSON.stringify({ leadId: lead.id, packageType: '增强展示版' })
});

const order = await request('/admin/orders', {
  method: 'POST',
  headers: ADMIN,
  body: JSON.stringify({ leadId: lead.id, quoteId: quote.id })
});

const payment = await request('/admin/payments', {
  method: 'POST',
  headers: ADMIN,
  body: JSON.stringify({
    orderId: order.id,
    paymentType: 'deposit',
    channel: 'WECHAT',
    amount: quote.depositAmount
  })
});

await request(`/admin/payments/${payment.id}/simulate-paid`, {
  method: 'POST',
  headers: ADMIN
});

await request('/admin/deliverables', {
  method: 'POST',
  headers: ADMIN,
  body: JSON.stringify({
    orderId: order.id,
    fileName: '账户中心验证交付包.zip',
    fileType: 'delivery',
    stage: '阶段演示',
    uploadedBy: '项目负责人'
  })
});

const portal = await loginAccount({ contact, displayName: '账户验证同学' });

await request(`/public/orders/${order.id}/tickets`, {
  method: 'POST',
  headers: { 'X-Student-Token': (portal.sessionToken || portal.account.token) },
  body: JSON.stringify({
    category: '账户中心',
    title: '验证账户聚合售后工单',
    content: '账户中心应该能看到该售后请求。',
    priority: 'NORMAL'
  })
});

const refreshed = await request('/public/accounts/me', {
  headers: { 'X-Student-Token': (portal.sessionToken || portal.account.token) }
});

if (refreshed.stats.leads < 1 || refreshed.stats.orders < 1 || refreshed.stats.paidPayments < 1 || refreshed.stats.files < 1 || refreshed.stats.tickets < 1) {
  throw new Error('account portal did not aggregate expected student assets');
}

if (!Array.isArray(refreshed.notices) || refreshed.notices.length < 1) {
  throw new Error('account portal did not generate student notices');
}

console.log(JSON.stringify({
  ok: true,
  account: {
    id: refreshed.account.id,
    contact: refreshed.account.contact,
    displayName: refreshed.account.displayName
  },
  stats: refreshed.stats,
  notices: refreshed.notices.length,
  lead: lead.id,
  order: order.id
}, null, 2));
