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

const suffix = Date.now();
const contentId = 'CMS-QA-BOUNDARY';
const styleId = 'STYLE-QA-BOUNDARY';
const ruleId = 'RULE-QA-BOUNDARY';
const negativeRuleId = 'RULE-QA-NEGATIVE';

const content = await request('/admin/content', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    id: contentId,
    slot: `  homepage-hero ${'x'.repeat(80)} `,
    title: `  商业化首页标题 ${'标题'.repeat(80)}  `,
    subtitle: '   Premium     Story   ',
    body: `  ${'运营内容应被限制长度，'.repeat(80)}  `,
    ctaLabel: `  打开方案控制台${'按钮'.repeat(20)}  `,
    ctaTarget: 'external-site',
    visualTag: `  premium ${'tag'.repeat(30)}  `,
    sortOrder: '5000',
    status: 'online'
  })
});

const style = await request('/admin/style-presets', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    id: styleId,
    name: `  商业视觉风格${'名'.repeat(40)}  `,
    tone: `  Premium     Control ${'tone'.repeat(20)} `,
    commercialHook: `  ${'风格钩子需要被限制长度，'.repeat(40)}  `,
    palette: '#FFFFFF, javascript:red, #000, #ffffff, rgb(0,0,0), #12abef, #bad',
    heroDirection: `  ${'Hero方向'.repeat(80)}  `,
    formDirection: `  ${'表单方向'.repeat(80)}  `,
    tableDirection: `  ${'表格方向'.repeat(80)}  `,
    chartDirection: `  ${'图表方向'.repeat(80)}  `,
    motionDirection: `  ${'动效方向'.repeat(80)}  `,
    status: 'enabled'
  })
});

const rule = await request('/admin/quote-rules', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    id: ruleId,
    ruleType: 'unknown',
    matchKeyword: `  Vue ${'keyword'.repeat(20)}  `,
    label: `  报价规则${'标签'.repeat(40)}  `,
    amount: '999999.987',
    description: `  ${'报价描述需要限长，'.repeat(50)}  `,
    sortOrder: '9999',
    enabled: 'true'
  })
});

const negativeRule = await request('/admin/quote-rules', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    id: negativeRuleId,
    ruleType: 'STYLE',
    label: '负数金额保护',
    amount: '-88.80',
    sortOrder: '-20',
    enabled: 'true'
  })
});

const lead = await request('/public/leads', {
  method: 'POST',
  body: JSON.stringify({
    projectType: '校园跑腿服务平台',
    visualStyle: '科技数据风',
    techStack: 'Spring Boot + Vue3 + Element Plus + MySQL',
    modules: ['登录注册', '用户管理', '预约/订单管理', '审核管理'],
    deliverables: ['源码结构说明', '数据库设计', '部署运行说明'],
    deadline: '30天内',
    budgetIntent: '商业展示预算',
    schoolRequirement: '验证空关键词报价规则不会污染报价备注。',
    contact: `hardening-${suffix}`
  })
});

const quote = await request('/admin/quotes', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({ leadId: lead.id, packageType: '标准答辩版' })
});

assert(content.slot.length === 48, 'content slot should be truncated');
assert(content.title.length === 80, 'content title should be truncated');
assert(content.body.length === 320, 'content body should be truncated');
assert(content.ctaLabel.length === 24, 'content cta label should be truncated');
assert(content.ctaTarget === 'studio', 'invalid content CTA target should fallback to studio');
assert(content.status === 'DRAFT', 'invalid content status should fallback to DRAFT');
assert(content.sortOrder === 999, 'content sortOrder should be clamped');

assert(style.name.length === 40, 'style name should be truncated');
assert(style.tone.length === 48, 'style tone should be truncated');
assert(style.commercialHook.length === 180, 'style hook should be truncated');
assert(style.palette.length === 4, 'style palette should keep only unique valid hex colors');
assert(style.palette.every((color) => /^#([0-9a-f]{3}|[0-9a-f]{6})$/.test(color)), 'style palette should contain normalized hex colors');
assert(style.status === 'INACTIVE', 'invalid style status should fallback to INACTIVE');

assert(rule.ruleType === 'STYLE', 'invalid quote rule type should fallback to STYLE');
assert(rule.matchKeyword.length === 60, 'quote rule keyword should be truncated');
assert(rule.label.length === 60, 'quote rule label should be truncated');
assert(Number(rule.amount) === 20000, 'quote rule amount should be clamped to max');
assert(rule.description.length === 180, 'quote rule description should be truncated');
assert(rule.sortOrder === 999, 'quote rule sortOrder should be clamped');
assert(Number(negativeRule.amount) === 0, 'negative quote rule amount should clamp to zero');
assert(negativeRule.sortOrder === 0, 'negative quote rule sortOrder should clamp to zero');
assert(!quote.pricingNotes.some((note) => note.includes('负数金额保护')), 'blank keyword STYLE rule should not pollute quote notes');

await request('/admin/content', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    id: contentId,
    slot: 'internal-quality',
    title: '内部质量校验占位',
    subtitle: 'Quality Control',
    body: '该记录用于验证内容治理边界，默认不在前台展示。',
    ctaLabel: '内部校验',
    ctaTarget: 'studio',
    visualTag: 'quality-control',
    sortOrder: '999',
    status: 'DRAFT'
  })
});

await request('/admin/style-presets', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    id: styleId,
    name: '内部质量校验风格',
    tone: 'Quality control',
    commercialHook: '用于验证字段清洗、调色板过滤和状态规范化，默认不参与公开展示。',
    palette: '#1f6feb,#22c55e,#f59e0b',
    heroDirection: '内部校验占位，不用于学生端首屏。',
    formDirection: '内部校验占位，不用于学生端表单。',
    tableDirection: '内部校验占位，不用于学生端表格。',
    chartDirection: '内部校验占位，不用于学生端图表。',
    motionDirection: '内部校验占位，不用于学生端动效。',
    status: 'INACTIVE'
  })
});

await request('/admin/quote-rules', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    id: ruleId,
    ruleType: 'STYLE',
    matchKeyword: 'QA-BOUNDARY',
    label: '内部质量校验规则',
    amount: '0',
    description: '用于验证报价规则清洗边界，默认禁用。',
    sortOrder: '999',
    enabled: 'false'
  })
});

await request('/admin/quote-rules', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    id: negativeRuleId,
    ruleType: 'STYLE',
    matchKeyword: 'QA-NEGATIVE',
    label: '内部负数保护规则',
    amount: '0',
    description: '用于验证负数金额保护，默认禁用。',
    sortOrder: '999',
    enabled: 'false'
  })
});

console.log(JSON.stringify({
  ok: true,
  content: {
    id: content.id,
    status: content.status,
    ctaTarget: content.ctaTarget,
    sortOrder: content.sortOrder
  },
  style: {
    id: style.id,
    status: style.status,
    palette: style.palette
  },
  rule: {
    id: rule.id,
    ruleType: rule.ruleType,
    amount: rule.amount,
    sortOrder: rule.sortOrder
  },
  negativeRule: {
    id: negativeRule.id,
    amount: negativeRule.amount,
    sortOrder: negativeRule.sortOrder
  },
  cleanup: {
    content: contentId,
    style: styleId,
    rules: [ruleId, negativeRuleId]
  },
  quote: {
    id: quote.id,
    pricingNotes: quote.pricingNotes
  }
}, null, 2));
