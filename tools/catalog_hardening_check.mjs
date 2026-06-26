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

async function postExpectFailure(path, payload) {
  const response = await fetch(`${API}${path}`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...SUPER
    },
    body: JSON.stringify(payload)
  });
  const body = await response.json();
  if (response.ok || body.ok) {
    throw new Error(`${path}: invalid payload unexpectedly passed`);
  }
  if (!body.requestId) {
    throw new Error(`${path}: error response did not include requestId`);
  }
  return body;
}

const id = 'PKG-QA-BOUNDARY';
const updated = await request('/admin/packages', {
  method: 'POST',
  headers: SUPER,
  body: JSON.stringify({
    id: `  ${id}  `,
    name: '  目录边界校验套餐  ',
    badge: '  内部校验  ',
    targetUser: '  运营校验  ',
    description: '  用于验证目录字段边界、金额规范化和公开状态隔离。  ',
    anchorPrice: '-99',
    depositRate: '9',
    includedItems: '  项目方案规划  |项目方案规划||数据库设计|部署运行说明|源码结构说明|接口说明|演示数据|答辩材料|超出限制',
    boundaries: '  不承诺答辩结果  ||新增模块需重新评估|不承诺答辩结果|价格绑定确认需求单',
    visualLevel: '  内部校验  ',
    deliveryCycle: '  按评估确认  ',
    sortOrder: '-12',
    status: 'inactive'
  })
});

if (updated.id !== id) {
  throw new Error(`package id was not trimmed: ${updated.id}`);
}

if (Number(updated.anchorPrice) !== 0) {
  throw new Error(`negative anchor price was not clamped: ${updated.anchorPrice}`);
}

if (Number(updated.depositRate) !== 0.8) {
  throw new Error(`deposit rate was not clamped: ${updated.depositRate}`);
}

if (updated.includedItems.length !== new Set(updated.includedItems).size || updated.includedItems.length > 8) {
  throw new Error('included items were not deduped and limited');
}

if (updated.boundaries.length !== new Set(updated.boundaries).size || updated.boundaries.length > 6) {
  throw new Error('boundaries were not deduped and limited');
}

if (updated.sortOrder !== 0 || updated.status !== 'INACTIVE') {
  throw new Error(`sort/status normalization failed: ${updated.sortOrder} / ${updated.status}`);
}

await postExpectFailure('/admin/packages', {
  id: 'PKG-QA-INVALID',
  name: '无效套餐',
  includedItems: '只有一项',
  boundaries: '只有一项',
  status: 'ACTIVE'
});

const publicPackages = await request('/public/packages');
if (publicPackages.some((item) => item.id === id)) {
  throw new Error('inactive hardening package leaked into public catalog');
}

console.log(JSON.stringify({
  ok: true,
  package: {
    id: updated.id,
    anchorPrice: updated.anchorPrice,
    depositRate: updated.depositRate,
    includedItems: updated.includedItems.length,
    boundaries: updated.boundaries.length,
    status: updated.status
  },
  publicPackages: publicPackages.length
}, null, 2));
