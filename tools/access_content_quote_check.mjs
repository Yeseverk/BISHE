const API = 'http://127.0.0.1:8088/api';
const SUPER = { 'X-Admin-Token': 'demo-admin-token' };
const CS = { 'X-Admin-Token': 'demo-cs-token' };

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

const session = await request('/admin/session', { headers: SUPER });
const users = await request('/admin/users', { headers: SUPER });
const contentBefore = await request('/admin/content', { headers: SUPER });
const rulesBefore = await request('/admin/quote-rules', { headers: SUPER });
const publicStyles = await request('/public/style-presets');
const adminStyles = await request('/admin/style-presets', { headers: SUPER });

const updatedContent = await request('/admin/content', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    id: 'CMS-HERO',
    slot: 'homepage-hero',
    title: '把普通毕设项目，包装成更有展示欲的答辩方案',
    subtitle: 'Premium Java Project Studio',
    body: '从需求评估、技术路线、视觉包装到答辩交付，全流程把学生项目打磨成可演示、可报价、可追踪的商业化方案。',
    ctaLabel: '立即配置方案',
    ctaTarget: 'studio',
    visualTag: 'neon-dashboard',
    sortOrder: '10',
    status: 'PUBLISHED'
  })
});

const vueRule = rulesBefore.find((rule) => rule.id === 'RULE-BASE-VUE');
const updatedRule = await request('/admin/quote-rules', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    id: vueRule.id,
    ruleType: vueRule.ruleType,
    matchKeyword: vueRule.matchKeyword,
    label: vueRule.label,
    amount: String(Math.max(Number(vueRule.amount || 0), 3200)),
    description: vueRule.description,
    sortOrder: String(vueRule.sortOrder),
    enabled: 'true'
  })
});

let permissionDenied = false;
try {
  await request('/admin/quote-rules', {
    method: 'POST',
    headers: CS,
    body: JSON.stringify({
      id: 'RULE-CS-DENIED',
      ruleType: 'STYLE',
      matchKeyword: '测试',
      label: '客服不应可改价',
      amount: '1'
    })
  });
} catch (error) {
  permissionDenied = error.message.includes('无权');
}

let stylePermissionDenied = false;
try {
  await request('/admin/style-presets', {
    method: 'POST',
    headers: CS,
    body: JSON.stringify({
      id: 'STYLE-CS-DENIED',
      name: '客服不应可改风格',
      tone: 'Denied',
      commercialHook: '权限检查',
      palette: '#ffffff,#000000'
    })
  });
} catch (error) {
  stylePermissionDenied = error.message.includes('无权');
}

const firstStyle =
  adminStyles.find((item) => item.id === 'STYLE-CYBER') ||
  adminStyles.find((item) => item.status === 'ACTIVE' && !item.id.includes('HARDEN') && !item.id.includes('QA')) ||
  adminStyles[0];
const updatedStyle = await request('/admin/style-presets', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    id: firstStyle.id,
    name: firstStyle.name,
    tone: firstStyle.tone,
    commercialHook: firstStyle.commercialHook,
    palette: firstStyle.palette.join(','),
    heroDirection: firstStyle.heroDirection,
    formDirection: firstStyle.formDirection,
    tableDirection: firstStyle.tableDirection,
    chartDirection: firstStyle.chartDirection,
    motionDirection: firstStyle.motionDirection,
    status: 'ACTIVE'
  })
});

const lead = await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: '校园跑腿服务平台',
    visualStyle: '科技数据风',
    techStack: 'Spring Boot + Vue3 + Element Plus + MySQL',
    modules: ['登录注册', '用户管理', '预约/订单管理', '审核管理', '统计报表', '文件上传'],
    deliverables: ['源码结构说明', '数据库设计', '接口说明', '部署运行说明'],
    deadline: '30天内',
    budgetIntent: '商业展示预算',
    schoolRequirement: '需要前后端分离，页面希望更像商业系统，答辩能讲清楚接口和数据库。',
    contact: 'wechat-access-check'
  })
});

const quote = await request('/admin/quotes', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({ leadId: lead.id, packageType: '增强展示版' })
});

if (!permissionDenied) {
  throw new Error('customer service role unexpectedly changed quote rules');
}

if (!stylePermissionDenied) {
  throw new Error('customer service role unexpectedly changed style presets');
}

if (!publicStyles.length || !adminStyles.length) {
  throw new Error('style preset library was not returned');
}

if (Number(quote.baseAmount || 0) < 3200) {
  throw new Error(`Vue quote rule was not applied, baseAmount=${quote.baseAmount}`);
}

if (!Array.isArray(quote.pricingNotes) || quote.pricingNotes.length === 0) {
  throw new Error('quote pricing notes were not returned');
}

console.log(JSON.stringify({
  ok: true,
  sessionRole: session.user.role,
  users: users.length,
  contentBlocksBefore: contentBefore.length,
  updatedContent: updatedContent.id,
  quoteRulesBefore: rulesBefore.length,
  stylePresets: {
    public: publicStyles.length,
    admin: adminStyles.length,
    updated: updatedStyle.id,
    permissionDenied: stylePermissionDenied
  },
  updatedRule: {
    id: updatedRule.id,
    amount: updatedRule.amount
  },
  permissionDenied,
  quote: {
    id: quote.id,
    baseAmount: quote.baseAmount,
    totalAmount: quote.totalAmount,
    pricingNotes: quote.pricingNotes
  }
}, null, 2));
