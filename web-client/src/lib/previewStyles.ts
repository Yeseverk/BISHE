// 配置台右侧"风格动态预览"：每种前端方案对应一套可感知的视觉语言
// 让学生选完技术栈，立刻看到"我的项目大概长这样"

export interface PreviewStyle {
  id: string;
  label: string; // 风格名
  desc: string; // 一句话风格定位
  // 预览用的视觉变量
  accent: string; // 主色
  accentSoft: string; // 主色浅
  surface: string; // 卡片背景
  pageBg: string; // 页面背景
  radius: string; // 圆角
  font: string; // 字体观感描述
  // 顶栏 / 侧栏风格
  topbar: string;
  sidebar: string;
}

// 以"前端方案 id"为键
export const PREVIEW_STYLES: Record<string, PreviewStyle> = {
  'jsp-page': {
    id: 'jsp-page',
    label: '传统服务端页面',
    desc: 'JSP 后端直出，朴素稳妥，老师熟悉的经典样子',
    accent: '#1f6feb',
    accentSoft: '#dbe9ff',
    surface: '#ffffff',
    pageBg: '#f1f3f6',
    radius: '4px',
    font: '宋体/微软雅黑观感',
    topbar: '#2c3e50',
    sidebar: '#34495e',
  },
  'jquery-bootstrap': {
    id: 'jquery-bootstrap',
    label: 'Bootstrap 经典后台',
    desc: 'jQuery + Bootstrap，课设最常见，简单实用',
    accent: '#0d6efd',
    accentSoft: '#cfe2ff',
    surface: '#ffffff',
    pageBg: '#f8f9fa',
    radius: '6px',
    font: 'Helvetica 系统字',
    topbar: '#212529',
    sidebar: '#343a40',
  },
  layui: {
    id: 'layui',
    label: 'Layui 管理界面',
    desc: '清爽的后台管理风，组件成型快',
    accent: '#16baaa',
    accentSoft: '#d3f3ef',
    surface: '#ffffff',
    pageBg: '#f2f2f2',
    radius: '2px',
    font: '简洁无衬线',
    topbar: '#393d49',
    sidebar: '#20222a',
  },
  'vue-element': {
    id: 'vue-element',
    label: 'Element Plus 现代后台',
    desc: 'Vue + Element Plus，前后端分离主流，界面规整专业',
    accent: '#409eff',
    accentSoft: '#d9ecff',
    surface: '#ffffff',
    pageBg: '#f0f2f5',
    radius: '8px',
    font: '现代无衬线',
    topbar: '#ffffff',
    sidebar: '#304156',
  },
  'react-antd': {
    id: 'react-antd',
    label: 'Ant Design 专业大气',
    desc: 'React + Ant Design，组件丰富，企业级质感',
    accent: '#1677ff',
    accentSoft: '#e6f0ff',
    surface: '#ffffff',
    pageBg: '#f5f5f5',
    radius: '10px',
    font: '现代无衬线',
    topbar: '#ffffff',
    sidebar: '#001529',
  },
};

export const DEFAULT_PREVIEW = PREVIEW_STYLES['vue-element'];
