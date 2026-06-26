// 图片占位工具（可选）
// 当前 web-client 使用纯 CSS 渐变，不依赖图片
// 如果未来需要添加图片，可使用以下工具

/**
 * 生成占位图 URL (使用 placeholder.com 服务)
 */
export function placeholder(width: number, height: number, text?: string): string {
  const bgColor = 'e5e7eb';
  const textColor = '9ca3af';
  const label = text || `${width}×${height}`;
  return `https://via.placeholder.com/${width}x${height}/${bgColor}/${textColor}?text=${encodeURIComponent(label)}`;
}

/**
 * 生成 SVG 占位符 (零依赖，内联 base64)
 */
export function svgPlaceholder(
  width: number,
  height: number,
  text: string,
  bgColor = '#f3f4f6',
  textColor = '#9ca3af'
): string {
  const svg = `
    <svg width="${width}" height="${height}" xmlns="http://www.w3.org/2000/svg">
      <rect width="100%" height="100%" fill="${bgColor}"/>
      <text
        x="50%"
        y="50%"
        text-anchor="middle"
        dy=".3em"
        fill="${textColor}"
        font-family="system-ui, sans-serif"
        font-size="14"
        font-weight="500"
      >
        ${text}
      </text>
    </svg>
  `;
  return `data:image/svg+xml;base64,${btoa(svg)}`;
}

/**
 * 生成渐变色背景（当前方案）
 */
export function gradientBg(type: 'blue' | 'violet' | 'teal' | 'amber' | 'rose' | 'slate'): string {
  const gradients = {
    blue: 'linear-gradient(135deg, #dce8ff 0%, #eef4ff 55%, #e7f6ff 100%)',
    violet: 'linear-gradient(135deg, #e7e0ff 0%, #f1ecff 55%, #fdeaff 100%)',
    teal: 'linear-gradient(135deg, #d8f5ee 0%, #e9fbf6 55%, #e6f6ff 100%)',
    amber: 'linear-gradient(135deg, #fdeccd 0%, #fff4e3 55%, #fff0ef 100%)',
    rose: 'linear-gradient(135deg, #ffe2ec 0%, #fff0f3 55%, #f3e8ff 100%)',
    slate: 'linear-gradient(135deg, #e2e8f5 0%, #eef2fb 55%, #e9f0ff 100%)',
  };
  return gradients[type];
}

// 使用示例：
//
// import { placeholder, svgPlaceholder, gradientBg } from './lib/images';
//
// <img src={placeholder(400, 300, '项目封面')} />
// <img src={svgPlaceholder(400, 300, '零依赖占位符')} />
// <div style={{ background: gradientBg('blue') }} />
