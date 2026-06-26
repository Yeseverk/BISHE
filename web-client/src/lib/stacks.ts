// 航恺 · 技术栈目录（覆盖传统到现代，贴合国内高校实际要求）
// preview 字段驱动配置台右侧的"风格动态预览"

export type StackCategory = 'backend' | 'frontend' | 'database' | 'extra';

export interface StackOption {
  id: string;
  name: string;
  category: StackCategory;
  // 一句话定位，帮学生判断适不适合自己学校
  note: string;
  // 适配标签：传统 / 主流 / 进阶
  tier: 'classic' | 'mainstream' | 'advanced';
}

// 后端框架（单选）
export const BACKEND_STACKS: StackOption[] = [
  { id: 'jsp-servlet', name: 'JSP + Servlet', category: 'backend', tier: 'classic', note: '最传统的 JavaWeb，老师指定 Tomcat/JSP 时首选' },
  { id: 'ssh', name: 'SSH (Struts2+Spring+Hibernate)', category: 'backend', tier: 'classic', note: '部分院校仍要求的经典三大框架' },
  { id: 'ssm', name: 'SSM (Spring+SpringMVC+MyBatis)', category: 'backend', tier: 'mainstream', note: '高校最主流，分层清晰，答辩好讲' },
  { id: 'springboot', name: 'Spring Boot', category: 'backend', tier: 'mainstream', note: '现代主流，开发快、部署简单' },
  { id: 'springcloud', name: 'Spring Cloud 微服务', category: 'backend', tier: 'advanced', note: '进阶项目，体现架构能力' },
];

// 前端方案（单选）
export const FRONTEND_STACKS: StackOption[] = [
  { id: 'jsp-page', name: 'JSP 页面 (内嵌)', category: 'frontend', tier: 'classic', note: '配合传统 MVC，后端直出页面' },
  { id: 'jquery-bootstrap', name: 'jQuery + Bootstrap', category: 'frontend', tier: 'classic', note: '简单实用，课设常见' },
  { id: 'layui', name: 'Layui', category: 'frontend', tier: 'mainstream', note: '后台管理界面快速成型' },
  { id: 'vue-element', name: 'Vue + Element Plus', category: 'frontend', tier: 'mainstream', note: '前后端分离主流，界面规整' },
  { id: 'react-antd', name: 'React + Ant Design', category: 'frontend', tier: 'advanced', note: '组件丰富，界面专业大气' },
];

// 数据库（多选）
export const DATABASE_STACKS: StackOption[] = [
  { id: 'mysql', name: 'MySQL', category: 'database', tier: 'mainstream', note: '高校默认，兼容性最好' },
  { id: 'redis', name: 'Redis', category: 'database', tier: 'mainstream', note: '缓存/会话，加分项' },
  { id: 'sqlserver', name: 'SQL Server', category: 'database', tier: 'classic', note: '部分院校指定' },
  { id: 'oracle', name: 'Oracle', category: 'database', tier: 'classic', note: '企业级课题常用' },
  { id: 'mongodb', name: 'MongoDB', category: 'database', tier: 'advanced', note: '非关系型场景' },
];

// 额外能力（多选，复杂度高的触发人工评估）
export const EXTRA_OPTIONS: StackOption[] = [
  { id: 'echarts', name: '数据可视化大屏', category: 'extra', tier: 'mainstream', note: 'ECharts 图表看板' },
  { id: 'pay', name: '支付接口对接', category: 'extra', tier: 'advanced', note: '微信/支付宝沙箱' },
  { id: 'oauth', name: '第三方登录', category: 'extra', tier: 'mainstream', note: '微信/QQ/钉钉登录' },
  { id: 'wechat', name: '微信小程序端', category: 'extra', tier: 'advanced', note: '配套小程序，需评估' },
  { id: 'ai', name: 'AI 对话能力', category: 'extra', tier: 'advanced', note: '接入大模型，需评估' },
  { id: 'im', name: '即时通讯/WebSocket', category: 'extra', tier: 'advanced', note: '实时消息推送' },
];

// 触发"复杂需求人工评估"的额外能力
export const NEEDS_REVIEW_EXTRAS = new Set(['pay', 'wechat', 'ai', 'im']);

// 首页技术栈概览（三组，覆盖传统→主流→前沿）
export const STACK_GROUPS = [
  {
    title: '传统稳妥型',
    tagline: 'Classic',
    desc: '老师指定 JSP/Servlet、SSM、SSH 等传统要求，分层清晰、答辩好讲，部署稳妥。',
    tags: ['JSP + Servlet', 'SSM', 'SSH', 'JSP + Bootstrap'],
  },
  {
    title: '主流均衡型',
    tagline: 'Mainstream',
    desc: '现代开发主流组合，开发效率高、界面规整，兼顾实用与展示效果。',
    tags: ['Spring Boot', 'Vue + Element Plus', 'Layui', 'MySQL + Redis'],
  },
  {
    title: '前沿进阶型',
    tagline: 'Advanced',
    desc: '微服务、可视化大屏、第三方能力等进阶方向，让项目更出彩、更有亮点。',
    tags: ['Spring Cloud', 'React + Ant Design', '数据大屏', 'AI 能力'],
  },
] as const;
