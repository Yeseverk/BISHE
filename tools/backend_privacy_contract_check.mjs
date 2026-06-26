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
  return body.data;
}

function assert(condition, message) {
  if (!condition) {
    throw new Error(message);
  }
}

const suffix = String(Date.now()).slice(-8);
const phone = `139${suffix}`;
const email = `privacy-${suffix}@example.com`;

const accountPortal = await request('/public/accounts/login', {
  method: 'POST',
  body: JSON.stringify({
    contact: phone,
    displayName: '隐私检查用户'
  })
});
const accountId = accountPortal.account.id;

const lead = await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: '宿舍报修管理系统',
    visualStyle: '商务系统风',
    techStack: 'Spring Boot + Thymeleaf + MySQL',
    modules: ['登录注册', '用户管理', '预约/订单管理', '审核管理'],
    deliverables: ['源码结构说明', '数据库设计', '部署运行说明'],
    deadline: '30天内',
    budgetIntent: '标准服务预算',
    schoolRequirement: '隐私契约检查需求，验证沟通日志和审计日志不会保存联系方式明文。',
    contact: phone
  })
});

const note = `客服备注：手机号 ${phone}，邮箱 ${email}，稍后同步需求确认单。`;
const updatedLead = await request(`/admin/leads/${lead.id}/logs`, {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({ content: note })
});

const latestLeadLog = updatedLead.communicationLogs.at(-1) || '';
assert(!latestLeadLog.includes(phone), 'lead communication log should not expose raw phone');
assert(!latestLeadLog.includes(email), 'lead communication log should not expose raw email');
assert(latestLeadLog.includes('****') && latestLeadLog.includes('***@example.com'), 'lead communication log should include masked contact markers');

const logs = await request('/admin/logs', { headers: SUPER });
const loginLog = logs.find((item) => item.targetId === accountId && item.action === 'STUDENT_LOGIN');
assert(loginLog, 'student login audit log should exist');
assert(!String(loginLog.content || '').includes(phone), 'student login audit should not expose raw phone');
assert(String(loginLog.content || '').includes('****'), 'student login audit should include masked phone');

const appendLog = logs.find((item) => item.targetId === lead.id && item.action === 'APPEND_COMMUNICATION_LOG');
assert(appendLog, 'lead append audit log should exist');
assert(!String(appendLog.content || '').includes(phone), 'lead append audit should not expose raw phone');
assert(!String(appendLog.content || '').includes(email), 'lead append audit should not expose raw email');

const notifications = await request('/admin/notifications', { headers: SUPER });
const accountNotice = notifications.find((item) => item.scene === 'STUDENT_ACCOUNT_CREATED' && String(item.content || '').includes('****'));
assert(accountNotice, 'student account notification should include masked contact');
assert(!notifications.some((item) => String(item.content || '').includes(phone)), 'notifications should not expose raw phone from privacy check');

console.log(JSON.stringify({
  ok: true,
  account: accountId,
  lead: lead.id,
  maskedSamples: {
    loginAudit: loginLog.content,
    leadLog: latestLeadLog,
    notification: accountNotice.content
  }
}, null, 2));
