import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const assetDir = join(root, 'frontend', 'public', 'visuals');
mkdirSync(assetDir, { recursive: true });

function dashboardAsset({ name, title, subtitle, bgA, bgB, accent, accent2, accent3, panels }) {
  const panelSvg = panels.map((panel) => `
    <g transform="translate(${panel.x} ${panel.y})">
      <rect width="${panel.w}" height="${panel.h}" rx="22" fill="rgba(255,255,255,${panel.opacity || 0.08})" stroke="rgba(255,255,255,0.18)"/>
      ${panel.type === 'bars' ? `
        <rect x="28" y="${panel.h - 86}" width="30" height="58" rx="12" fill="${accent}"/>
        <rect x="74" y="${panel.h - 132}" width="30" height="104" rx="12" fill="${accent2}"/>
        <rect x="120" y="${panel.h - 108}" width="30" height="80" rx="12" fill="${accent3}"/>
        <rect x="166" y="${panel.h - 156}" width="30" height="128" rx="12" fill="${accent}"/>
        <path d="M28 ${panel.h - 150} C86 ${panel.h - 188}, 138 ${panel.h - 74}, 214 ${panel.h - 122} S330 ${panel.h - 160}, 386 ${panel.h - 70}" fill="none" stroke="${accent2}" stroke-width="8" stroke-linecap="round"/>
      ` : ''}
      ${panel.type === 'list' ? Array.from({ length: 5 }).map((_, index) => `
        <rect x="26" y="${30 + index * 42}" width="${panel.w - 52}" height="24" rx="12" fill="rgba(255,255,255,${0.09 + index * 0.018})"/>
        <circle cx="${panel.w - 46}" cy="${42 + index * 42}" r="8" fill="${index % 2 ? accent2 : accent}"/>
      `).join('') : ''}
      ${panel.type === 'cards' ? Array.from({ length: 4 }).map((_, index) => `
        <rect x="${24 + (index % 2) * ((panel.w - 66) / 2 + 18)}" y="${28 + Math.floor(index / 2) * ((panel.h - 72) / 2 + 18)}" width="${(panel.w - 66) / 2}" height="${(panel.h - 72) / 2}" rx="18" fill="rgba(255,255,255,0.1)" stroke="rgba(255,255,255,0.12)"/>
        <rect x="${44 + (index % 2) * ((panel.w - 66) / 2 + 18)}" y="${54 + Math.floor(index / 2) * ((panel.h - 72) / 2 + 18)}" width="${58 + index * 14}" height="12" rx="6" fill="${index % 2 ? accent3 : accent}"/>
      `).join('') : ''}
    </g>
  `).join('');

  return `<svg xmlns="http://www.w3.org/2000/svg" width="1440" height="980" viewBox="0 0 1440 980" fill="none">
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="1440" y2="980">
      <stop stop-color="${bgA}"/>
      <stop offset="1" stop-color="${bgB}"/>
    </linearGradient>
    <radialGradient id="glow1" cx="0" cy="0" r="1" gradientUnits="userSpaceOnUse" gradientTransform="translate(1090 126) rotate(132) scale(680 520)">
      <stop stop-color="${accent}" stop-opacity="0.48"/>
      <stop offset="1" stop-color="${accent}" stop-opacity="0"/>
    </radialGradient>
    <radialGradient id="glow2" cx="0" cy="0" r="1" gradientUnits="userSpaceOnUse" gradientTransform="translate(240 810) rotate(-24) scale(560 420)">
      <stop stop-color="${accent2}" stop-opacity="0.32"/>
      <stop offset="1" stop-color="${accent2}" stop-opacity="0"/>
    </radialGradient>
    <filter id="shadow" x="-20%" y="-20%" width="140%" height="140%">
      <feDropShadow dx="0" dy="30" stdDeviation="28" flood-color="#000" flood-opacity="0.35"/>
    </filter>
  </defs>
  <rect width="1440" height="980" rx="44" fill="url(#bg)"/>
  <rect width="1440" height="980" rx="44" fill="url(#glow1)"/>
  <rect width="1440" height="980" rx="44" fill="url(#glow2)"/>
  <g opacity="0.16">
    ${Array.from({ length: 24 }).map((_, index) => `<path d="M0 ${index * 44 + 8}H1440" stroke="white"/>`).join('')}
    ${Array.from({ length: 34 }).map((_, index) => `<path d="M${index * 44 + 6} 0V980" stroke="white"/>`).join('')}
  </g>
  <g filter="url(#shadow)">
    <rect x="84" y="84" width="1272" height="812" rx="38" fill="rgba(8,13,26,0.72)" stroke="rgba(255,255,255,0.2)"/>
    <rect x="84" y="84" width="1272" height="76" rx="38" fill="rgba(255,255,255,0.1)"/>
    <circle cx="132" cy="122" r="12" fill="${accent3}"/>
    <circle cx="170" cy="122" r="12" fill="${accent2}"/>
    <circle cx="208" cy="122" r="12" fill="${accent}"/>
    <text x="270" y="130" fill="white" font-family="Microsoft YaHei, Arial" font-size="24" font-weight="800">${title}</text>
    <text x="1020" y="130" fill="rgba(255,255,255,0.66)" font-family="Arial" font-size="18">${subtitle}</text>
    <rect x="118" y="196" width="228" height="656" rx="30" fill="rgba(255,255,255,0.08)" stroke="rgba(255,255,255,0.16)"/>
    ${Array.from({ length: 7 }).map((_, index) => `
      <rect x="150" y="${242 + index * 76}" width="164" height="38" rx="19" fill="${index === 1 ? accent : 'rgba(255,255,255,0.1)'}" opacity="${index === 1 ? 0.96 : 1}"/>
    `).join('')}
    <g transform="translate(386 196)">
      <rect width="936" height="132" rx="30" fill="rgba(255,255,255,0.08)" stroke="rgba(255,255,255,0.16)"/>
      ${Array.from({ length: 4 }).map((_, index) => `
        <g transform="translate(${30 + index * 222} 28)">
          <rect width="190" height="76" rx="22" fill="rgba(255,255,255,0.08)"/>
          <text x="22" y="34" fill="rgba(255,255,255,0.65)" font-family="Microsoft YaHei, Arial" font-size="16">${['线索评分','报价范围','交付进度','售后状态'][index]}</text>
          <text x="22" y="64" fill="${[accent, accent2, accent3, '#ffffff'][index]}" font-family="Arial" font-size="30" font-weight="800">${['92','¥4.2K','68%','12h'][index]}</text>
        </g>
      `).join('')}
    </g>
    ${panelSvg}
  </g>
  <text x="90" y="938" fill="rgba(255,255,255,0.46)" font-family="Arial" font-size="16">Generated workspace asset: ${name}</text>
</svg>`;
}

const assets = [
  {
    file: 'hero-dashboard.svg',
    args: {
      name: 'hero-dashboard',
      title: 'Java 毕设方案指挥中心',
      subtitle: 'Lead / Quote / Order / Delivery',
      bgA: '#06121f',
      bgB: '#210a2b',
      accent: '#40f2ff',
      accent2: '#b7ff4a',
      accent3: '#ff4d9d',
      panels: [
        { x: 386, y: 360, w: 430, h: 230, type: 'bars' },
        { x: 846, y: 360, w: 476, h: 230, type: 'cards' },
        { x: 386, y: 622, w: 430, h: 230, type: 'list' },
        { x: 846, y: 622, w: 476, h: 230, type: 'bars' }
      ]
    }
  },
  {
    file: 'case-campus-trade.svg',
    args: {
      name: 'case-campus-trade',
      title: '校园二手交易平台',
      subtitle: 'Spring Boot + Vue3',
      bgA: '#07131a',
      bgB: '#162d2b',
      accent: '#31e8ff',
      accent2: '#33f3a5',
      accent3: '#ffd166',
      panels: [
        { x: 386, y: 360, w: 936, h: 230, type: 'cards' },
        { x: 386, y: 622, w: 430, h: 230, type: 'list' },
        { x: 846, y: 622, w: 476, h: 230, type: 'bars' }
      ]
    }
  },
  {
    file: 'case-academic-lab.svg',
    args: {
      name: 'case-academic-lab',
      title: '实验室设备预约系统',
      subtitle: 'SSM + JSP + Tomcat',
      bgA: '#071327',
      bgB: '#102e68',
      accent: '#6aa8ff',
      accent2: '#40f2ff',
      accent3: '#ffd36a',
      panels: [
        { x: 386, y: 360, w: 430, h: 230, type: 'list' },
        { x: 846, y: 360, w: 476, h: 230, type: 'cards' },
        { x: 386, y: 622, w: 936, h: 230, type: 'bars' }
      ]
    }
  },
  {
    file: 'case-exam-business.svg',
    args: {
      name: 'case-exam-business',
      title: '在线考试管理系统',
      subtitle: 'Spring Boot + Thymeleaf',
      bgA: '#16120b',
      bgB: '#34200f',
      accent: '#ffd36a',
      accent2: '#ff875a',
      accent3: '#40f2ff',
      panels: [
        { x: 386, y: 360, w: 430, h: 230, type: 'bars' },
        { x: 846, y: 360, w: 476, h: 230, type: 'list' },
        { x: 386, y: 622, w: 936, h: 230, type: 'cards' }
      ]
    }
  }
];

for (const asset of assets) {
  writeFileSync(join(assetDir, asset.file), dashboardAsset(asset.args), 'utf8');
}

console.log(JSON.stringify({ ok: true, assets: assets.map((asset) => join(assetDir, asset.file)) }, null, 2));
