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

const headers = { 'X-Admin-Token': ADMIN_TOKEN };

const templates = await request('/admin/templates', { headers });
const analyticsBefore = await request('/admin/analytics', { headers });
const logsBefore = await request('/admin/logs', { headers });
const noticesBefore = await request('/admin/notifications', { headers });
const contact = `ops-demo-${Date.now()}@example.com`;

const lead = await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: '实验室设备预约系统',
    visualStyle: '学院蓝专业风',
    techStack: 'SSM + JSP + Bootstrap + MySQL',
    modules: ['登录注册', '设备档案', '预约/订单管理', '审核管理', '公告通知'],
    deliverables: ['源码结构说明', '数据库设计', '部署运行说明'],
    deadline: '30天内',
    budgetIntent: '标准预算',
    schoolRequirement: '老师要求 Tomcat 部署，页面清楚稳妥。',
    contact
  })
});

if (!lead.qualityLevel || Number(lead.qualityScore || 0) <= 0) {
  throw new Error('lead quality score was not returned');
}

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

const file = await request('/admin/deliverables', {
  method: 'POST',
  headers,
  body: JSON.stringify({
    orderId: order.id,
    fileName: '阶段演示资料.zip',
    fileType: 'delivery',
    stage: '阶段演示',
    uploadedBy: '项目负责人'
  })
});

const portal = await loginAccount({ contact, displayName: '运营流程验证同学' });
const studentHeaders = { 'X-Student-Token': (portal.sessionToken || portal.account.token) };

const publicUpload = await request(`/public/orders/${order.id}/files`, {
  method: 'POST',
  headers: studentHeaders,
  body: JSON.stringify({
    fileName: '任务书要求.pdf',
    fileType: 'requirement',
    stage: '用户资料',
    uploadedBy: '学生'
  })
});

const publicFiles = await request(`/public/orders/${order.id}/files`, { headers: studentHeaders });

const progressedOrder = await request(`/admin/orders/${order.id}/status?status=DEMO_READY`, {
  method: 'PATCH',
  headers
});

const ticket = await request(`/public/orders/${order.id}/tickets`, {
  method: 'POST',
  headers: studentHeaders,
  body: JSON.stringify({
    category: '运行问题',
    title: '本地运行报错需要协助',
    content: '验证售后工单提交流程。',
    priority: 'NORMAL'
  })
});

const acceptedTicket = await request(`/admin/tickets/${ticket.id}/handle`, {
  method: 'POST',
  headers,
  body: JSON.stringify({
    status: 'IN_PROGRESS',
    handler: '客服',
    resolution: '已受理，正在排查'
  })
});

const resolvedTicket = await request(`/admin/tickets/${ticket.id}/handle`, {
  method: 'POST',
  headers,
  body: JSON.stringify({
    status: 'RESOLVED',
    handler: '客服',
    resolution: '已确认运行步骤并同步用户'
  })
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

const paidPayment = await request(`/admin/payments/${payment.id}/simulate-paid`, {
  method: 'POST',
  headers
});

if (paidPayment.status !== 'PAID') {
  throw new Error(`payment was not marked paid before refund flow: ${paidPayment.status}`);
}

const refund = await request('/admin/refunds', {
  method: 'POST',
  headers,
  body: JSON.stringify({
    paymentId: payment.id,
    orderId: order.id,
    requestAmount: String(quote.depositAmount),
    reason: '验证退款审核流程'
  })
});

const reviewed = await request(`/admin/refunds/${refund.id}/review`, {
  method: 'POST',
  headers,
  body: JSON.stringify({
    approved: 'false',
    approvedAmount: '0',
    reviewedBy: '财务'
  })
});

const analyticsAfter = await request('/admin/analytics', { headers });
const logsAfter = await request('/admin/logs', { headers });
const noticesAfter = await request('/admin/notifications', { headers });
const unreadNotice = noticesAfter.find((item) => !item.read);
const markedNotice = unreadNotice
  ? await request(`/admin/notifications/${unreadNotice.id}/read`, { method: 'POST', headers })
  : null;

console.log(JSON.stringify({
  ok: true,
  templates: templates.length,
  analytics: {
    funnelStages: analyticsAfter.funnel.length,
    paidRevenue: analyticsAfter.finance.paidRevenue,
    techStackKinds: Object.keys(analyticsAfter.techStacks).length,
    previousFunnelStages: analyticsBefore.funnel.length
  },
  audit: {
    logsBefore: logsBefore.length,
    logsAfter: logsAfter.length,
    notificationsBefore: noticesBefore.length,
    notificationsAfter: noticesAfter.length,
    markedRead: markedNotice ? markedNotice.read : false
  },
  order: order.id,
  leadQuality: {
    score: lead.qualityScore,
    level: lead.qualityLevel
  },
  orderProgress: {
    status: progressedOrder.status,
    stage: progressedOrder.currentStage,
    progressPercent: progressedOrder.progressPercent
  },
  afterSales: {
    created: ticket.id,
    accepted: acceptedTicket.status,
    resolved: resolvedTicket.status
  },
  publicFiles: publicFiles.length,
  deliverables: [file.id, publicUpload.id],
  refund: {
    id: reviewed.id,
    status: reviewed.status
  }
}, null, 2));
