import { readFileSync, readdirSync, statSync } from 'node:fs';
import { join, resolve } from 'node:path';

const root = resolve('.');
const prd = readFileSync(join(root, 'bishe-platform-prd.md'), 'utf8');

function walk(dir, results = []) {
  for (const name of readdirSync(dir)) {
    if (['node_modules', 'target', 'build-output', '.vite-cache'].includes(name)) {
      continue;
    }
    const file = join(dir, name);
    const stat = statSync(file);
    if (stat.isDirectory()) {
      walk(file, results);
    } else if (/\.(java|js|css|mjs|yml|md)$/.test(name)) {
      results.push(file);
    }
  }
  return results;
}

const sourceText = walk(root)
  .filter((file) => !file.endsWith('bishe-platform-prd.md'))
  .map((file) => readFileSync(file, 'utf8'))
  .join('\n');

const sections = prd
  .split(/\r?\n/)
  .filter((line) => line.startsWith('#'))
  .map((line) => line.trim());

const checks = [
  ['用户登录与账户', ['StudentAccount', 'accountPortal', '/accounts/login']],
  ['后台角色', ['AdminUser', 'AccessControlService', 'roleTokens']],
  ['风格库', ['StylePreset', 'style-presets', 'style-library']],
  ['内容管理', ['ContentBlock', '/admin/content', 'content-ops']],
  ['报价规则', ['QuoteRule', 'quote-rules', 'pricingNotes']],
  ['通知系统', ['NotificationItem', 'notifications', 'notify']],
  ['文件与资料管理', ['DeliverableFile', 'deliverables', 'uploadOrderRequirement']],
  ['客服跟进策略', ['follow', 'playbook', '话术', 'strategy']],
  ['套餐建议', ['package', '套餐', 'ServicePackage']],
  ['数据备份', ['backup', 'snapshot', 'export']],
  ['退款规则', ['Refund', 'reviewRefund', 'refunds']],
  ['支付回调', ['handleCallback', 'payment-callback', 'callbackPayload']],
  ['数据分析指标', ['analytics', 'funnel', 'finance']],
  ['合规边界', ['guardrails', '禁止承诺', '服务边界']]
];

const coverage = checks.map(([name, needles]) => ({
  name,
  hits: needles.filter((needle) => sourceText.includes(needle)),
  missing: needles.filter((needle) => !sourceText.includes(needle))
}));

console.log(JSON.stringify({ sections, coverage }, null, 2));
