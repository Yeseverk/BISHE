// 航恺 · className 合并工具（零依赖）
// 过滤掉假值，拼接为空格分隔的字符串。
// 注：不做 Tailwind 冲突去重，写样式时注意不要对同一属性叠加冲突类即可。

type ClassValue = string | number | false | null | undefined | ClassValue[];

export function cn(...inputs: ClassValue[]): string {
  const out: string[] = [];
  for (const item of inputs) {
    if (!item) continue;
    if (Array.isArray(item)) {
      const inner = cn(...item);
      if (inner) out.push(inner);
    } else {
      out.push(String(item));
    }
  }
  return out.join(' ');
}
