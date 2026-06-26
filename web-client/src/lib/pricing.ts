// 航恺 · 配置台报价估算
// 注意：前台只给"参考区间"，最终价格由人工评估确认（贴合 PRD：不自动暴露最终价）

import {
  BACKEND_STACKS,
  FRONTEND_STACKS,
  DATABASE_STACKS,
  EXTRA_OPTIONS,
  NEEDS_REVIEW_EXTRAS,
  type StackOption,
} from './stacks';

export interface ConfigSelection {
  projectType: string;
  backend: string; // 单选 id
  frontend: string; // 单选 id
  databases: string[]; // 多选 id
  extras: string[]; // 多选 id
  scale: 'course' | 'graduation'; // 课设 / 毕设
}

export interface PriceEstimate {
  low: number;
  high: number;
  needsReview: boolean; // 是否触发人工评估
  reviewReasons: string[];
}

// 基础区间（按规模）
const BASE: Record<ConfigSelection['scale'], [number, number]> = {
  course: [600, 1200],
  graduation: [1500, 2800],
};

// 后端栈系数（进阶更贵）
const TIER_ADD: Record<StackOption['tier'], number> = {
  classic: 0,
  mainstream: 200,
  advanced: 600,
};

function findTier(list: StackOption[], id: string): StackOption['tier'] | null {
  const found = list.find((s) => s.id === id);
  return found ? found.tier : null;
}

export function estimatePrice(sel: ConfigSelection): PriceEstimate {
  let [low, high] = BASE[sel.scale];
  const reviewReasons: string[] = [];

  // 后端栈
  const beTier = findTier(BACKEND_STACKS, sel.backend);
  if (beTier) {
    low += TIER_ADD[beTier];
    high += TIER_ADD[beTier] + 200;
  }

  // 前端栈
  const feTier = findTier(FRONTEND_STACKS, sel.frontend);
  if (feTier === 'advanced') {
    low += 200;
    high += 400;
  } else if (feTier === 'mainstream') {
    low += 100;
    high += 200;
  }

  // 数据库：第一个含在基础内，额外每个加价
  const extraDb = Math.max(0, sel.databases.length - 1);
  low += extraDb * 150;
  high += extraDb * 250;

  // 额外能力
  sel.extras.forEach((id) => {
    const opt = EXTRA_OPTIONS.find((e) => e.id === id);
    if (!opt) return;
    const add = opt.tier === 'advanced' ? 500 : 300;
    low += add;
    high += add + 200;
    if (NEEDS_REVIEW_EXTRAS.has(id)) {
      reviewReasons.push(opt.name);
    }
  });

  // 毕设规模 + 多个进阶能力 → 人工评估
  const needsReview = reviewReasons.length > 0;

  return {
    low: Math.round(low / 100) * 100,
    high: Math.round(high / 100) * 100,
    needsReview,
    reviewReasons,
  };
}

export function formatMoney(n: number): string {
  return '¥' + n.toLocaleString('zh-CN');
}
