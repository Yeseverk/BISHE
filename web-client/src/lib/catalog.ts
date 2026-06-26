export interface ProjectItem {
  id: string;
  title: string;
  category: string;
  subcategory: string;
  description: string;
  longDescription: string;
  price: number;
  originalPrice: number;
  cover: string;
  accent: string;
  stack: string[];
  modules: string[];
  deliverables: string[];
  highlights: string[];
  rating: number;
  views: number;
  sold: number;
  duration: string;
}

export const PROJECTS: ProjectItem[] = [
  {
    id: 'spring-campus-food',
    title: '基于 Spring Boot 的在线校园订餐平台',
    category: 'Spring Boot',
    subcategory: '校园服务',
    description: '外卖档口、菜品、订单、评价、后台统计一体化项目。',
    longDescription:
      '面向高校食堂和校园外卖场景，覆盖用户下单、商家出餐、后台审核、订单统计、评价管理等核心链路。适合作为毕业设计或课程设计的完整商业化项目展示。',
    price: 299,
    originalPrice: 499,
    cover: '/images/case-campus.svg',
    accent: '#7c8cff',
    stack: ['Spring Boot', 'MySQL', 'Vue', 'Element UI'],
    modules: ['用户登录', '菜品管理', '购物车', '订单支付', '评价管理', '数据看板'],
    deliverables: ['源码', '数据库SQL', '运行说明', '答辩PPT'],
    highlights: ['前后端分离', '业务链路完整', '适合答辩演示'],
    rating: 4.9,
    views: 1256,
    sold: 328,
    duration: '5-7 天',
  },
  {
    id: 'vue-second-hand',
    title: '基于 Vue 的校园二手交易平台',
    category: 'Vue',
    subcategory: '电商交易',
    description: '商品发布、收藏、留言、下单和后台管理完整闭环。',
    longDescription:
      '围绕校园闲置交易设计，包含商品发布、分类浏览、收藏评论、订单流转、管理员审核等功能，界面展示效果强，适合需要“看起来像真实产品”的同学。',
    price: 259,
    originalPrice: 429,
    cover: '/images/case-shop.svg',
    accent: '#4ade80',
    stack: ['Spring Boot', 'Vue 3', 'MySQL', 'Redis'],
    modules: ['商品发布', '分类筛选', '收藏评论', '订单管理', '用户中心', '后台审核'],
    deliverables: ['源码', '数据库SQL', '部署说明', '论文结构建议'],
    highlights: ['商城体验完整', '页面观感强', '可扩展支付'],
    rating: 4.8,
    views: 982,
    sold: 246,
    duration: '4-6 天',
  },
  {
    id: 'python-hotel',
    title: '基于 Python 的酒店预约管理系统',
    category: 'Python',
    subcategory: '预约管理',
    description: '房型、预订、入住、退房、财务报表一体化。',
    longDescription:
      '适合 Python 技术路线要求，覆盖酒店业务中的预订、房态、入住、退房、财务统计等模块，配套数据库设计清晰，答辩讲解成本低。',
    price: 199,
    originalPrice: 369,
    cover: '/images/case-lab.svg',
    accent: '#60a5fa',
    stack: ['Python', 'Flask', 'MySQL', 'Bootstrap'],
    modules: ['房态管理', '预约登记', '入住退房', '客户管理', '财务统计', '后台权限'],
    deliverables: ['源码', '数据库SQL', '运行说明'],
    highlights: ['结构清晰', '业务易讲', '部署简单'],
    rating: 4.7,
    views: 755,
    sold: 189,
    duration: '3-5 天',
  },
  {
    id: 'android-community',
    title: '基于 Android 的社区服务 App',
    category: 'Android',
    subcategory: '移动应用',
    description: '社区公告、报修、活动、邻里互助和后台管理。',
    longDescription:
      '移动端毕业设计常见高分题材，包含 App 端和管理端基础能力，适合学校要求移动应用或前后端联动展示的场景。',
    price: 299,
    originalPrice: 499,
    cover: '/images/case-data.svg',
    accent: '#38bdf8',
    stack: ['Android', 'Spring Boot', 'MySQL'],
    modules: ['公告浏览', '在线报修', '活动报名', '邻里互助', '消息通知', '后台管理'],
    deliverables: ['App源码', '后端源码', '数据库SQL', '运行说明'],
    highlights: ['移动端展示', '前后端联动', '题材实用'],
    rating: 4.8,
    views: 634,
    sold: 142,
    duration: '7-10 天',
  },
  {
    id: 'exam-system',
    title: '基于 Spring Boot 的在线考试系统',
    category: 'Spring Boot',
    subcategory: '在线教育',
    description: '题库、试卷、考试、自动判分和成绩分析。',
    longDescription:
      '在线教育方向的经典项目，业务规则完整，包含题库管理、试卷配置、考试记录、自动判分、成绩统计等模块，适合答辩时展示算法和数据库设计。',
    price: 269,
    originalPrice: 459,
    cover: '/images/case-exam.svg',
    accent: '#a78bfa',
    stack: ['Spring Boot', 'Thymeleaf', 'MySQL', 'ECharts'],
    modules: ['题库管理', '试卷管理', '在线考试', '自动判分', '成绩分析', '权限控制'],
    deliverables: ['源码', '数据库SQL', '接口说明', '答辩演示稿'],
    highlights: ['功能密度高', '统计图表完整', '答辩素材充足'],
    rating: 4.9,
    views: 1168,
    sold: 301,
    duration: '5-8 天',
  },
  {
    id: 'library-manage',
    title: '图书馆借阅管理系统',
    category: 'Java',
    subcategory: '信息管理',
    description: '图书入库、借还流转、逾期提醒和读者管理。',
    longDescription:
      '传统 Java Web 方向稳妥项目，功能清晰、表设计规整，适合学校要求 JSP、Servlet、SSM 等传统技术栈的课程设计。',
    price: 169,
    originalPrice: 299,
    cover: '/images/case-library.svg',
    accent: '#f59e0b',
    stack: ['JavaWeb', 'Servlet', 'JSP', 'MySQL'],
    modules: ['图书管理', '借阅归还', '逾期提醒', '读者管理', '管理员后台'],
    deliverables: ['源码', '数据库SQL', '运行说明'],
    highlights: ['传统路线稳', '讲解简单', '交付快速'],
    rating: 4.6,
    views: 842,
    sold: 215,
    duration: '2-4 天',
  },
];

export const CATEGORIES = ['全部', ...Array.from(new Set(PROJECTS.map((item) => item.category)))];

const PROJECT_ALIASES: Record<string, string> = {
  'spring-boot-campus-food': 'spring-campus-food',
  'campus-food': 'spring-campus-food',
  'vue-campus-second-hand': 'vue-second-hand',
  'second-hand': 'vue-second-hand',
  'python-hotel-manage': 'python-hotel',
  'hotel-manage': 'python-hotel',
  'android-community-app': 'android-community',
  'spring-boot-exam-system': 'exam-system',
  'java-library-manage': 'library-manage',
};

export function findProject(id: string | undefined) {
  if (!id) return undefined;
  const normalized = id.trim().toLowerCase();
  const alias = PROJECT_ALIASES[normalized];
  return PROJECTS.find((project) => project.id === normalized || project.id === alias);
}

export function formatPrice(value: number) {
  return `¥${value.toLocaleString('zh-CN')}`;
}
