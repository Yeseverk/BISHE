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
  return { response, body };
}

function assert(condition, message) {
  if (!condition) {
    throw new Error(message);
  }
}

const contact = ` normalized-${Date.now()} `;
const create = await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: ' 校园二手交易平台 ',
    visualStyle: ' 暗色高级风 ',
    techStack: ' Spring Boot + Vue3 + Element Plus + MySQL ',
    modules: [' 登录注册 ', '用户管理', '用户管理', ' 统计报表 ', '  '],
    deliverables: [' 源码结构说明 ', '数据库设计', '数据库设计'],
    deadline: ' 30天内 ',
    budgetIntent: ' 希望做得精致一点 ',
    schoolRequirement: '  老师要求能本地运行，并且答辩时页面展示要成熟、干净、像商业系统。  ',
    contact
  })
});

assert(create.response.ok && create.body.ok, 'normalized lead should be created');

const leads = await request('/admin/leads', { headers: ADMIN });
assert(leads.response.ok && leads.body.ok, 'admin leads should be readable');
const saved = leads.body.data.find((item) => item.id === create.body.data.id);
assert(saved, 'created lead should be visible in admin leads');
assert(saved.projectType === '校园二手交易平台', 'projectType should be trimmed');
assert(saved.visualStyle === '暗色高级风', 'visualStyle should be trimmed');
assert(saved.contact === contact.trim(), 'contact should be trimmed');
assert(saved.modules.length === 3, 'modules should be deduplicated and blank values removed');
assert(saved.modules.includes('统计报表'), 'cleaned modules should preserve valid values');
assert(saved.deliverables.length === 2, 'deliverables should be deduplicated');

const rejected = await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: '校园二手交易平台',
    visualStyle: '暗色高级风',
    techStack: 'Spring Boot + Vue3 + Element Plus + MySQL',
    modules: ['登录注册', ' 登录注册 ', ' '],
    deliverables: ['源码结构说明', '数据库设计'],
    deadline: '30天内',
    budgetIntent: '先评估方案',
    schoolRequirement: '老师要求能本地运行。',
    contact: 'student-check'
  })
});

assert(rejected.response.status === 400, 'dirty duplicated module list should be rejected after cleaning');
assert(rejected.body.ok === false, 'rejected lead should use ApiResponse failure shape');
assert(rejected.body.message.includes('有效功能模块'), 'rejected lead should explain cleaned module requirement');
assert(/^REQ-[A-Z0-9]{12}$/.test(rejected.body.requestId || ''), 'rejected lead should include requestId');

console.log(JSON.stringify({
  ok: true,
  lead: create.body.data.id,
  normalized: {
    projectType: saved.projectType,
    contact: saved.contact,
    modules: saved.modules,
    deliverables: saved.deliverables
  },
  rejected: {
    message: rejected.body.message,
    requestId: rejected.body.requestId
  }
}, null, 2));
