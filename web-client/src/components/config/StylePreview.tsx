import type { PreviewStyle } from '../../lib/previewStyles';

// 根据所选前端方案，实时渲染一个"模拟后台界面"
// 让学生直观看到不同技术栈的界面观感差异
export default function StylePreview({
  style,
  projectType,
}: {
  style: PreviewStyle;
  projectType: string;
}) {
  return (
    <div className="glass overflow-hidden rounded-3xl">
      {/* 风格说明条 */}
      <div className="flex items-center justify-between border-b border-[var(--border-default)] px-5 py-3">
        <div>
          <div className="text-sm font-semibold text-[var(--text-primary)]">{style.label}</div>
          <div className="text-xs text-[var(--text-tertiary)]">{style.desc}</div>
        </div>
        <div
          className="h-6 w-6 rounded-full ring-2 ring-[var(--glass-border)]"
          style={{ background: style.accent }}
        />
      </div>

      {/* 模拟界面(按所选风格变色/变圆角) */}
      <div className="p-4" style={{ background: style.pageBg }}>
        {/* 浏览器条 */}
        <div className="mb-3 flex items-center gap-1.5">
          <span className="h-2.5 w-2.5 rounded-full bg-[#ff5f57]" />
          <span className="h-2.5 w-2.5 rounded-full bg-[#febc2e]" />
          <span className="h-2.5 w-2.5 rounded-full bg-[#28c840]" />
        </div>

        <div
          className="overflow-hidden"
          style={{ borderRadius: style.radius, background: style.surface }}
        >
          {/* 顶栏 */}
          <div
            className="flex items-center justify-between px-4 py-2.5"
            style={{
              background: style.topbar,
              color: isLight(style.topbar) ? '#1d1d1f' : '#ffffff',
            }}
          >
            <span className="text-xs font-semibold">{projectType}</span>
            <span className="text-[10px] opacity-70">管理后台</span>
          </div>

          <div className="flex" style={{ minHeight: 200 }}>
            {/* 侧栏 */}
            <div
              className="w-1/3 px-3 py-3"
              style={{ background: style.sidebar }}
            >
              {['首页', '用户管理', '数据列表', '统计分析', '系统设置'].map((m, i) => (
                <div
                  key={m}
                  className="mb-1.5 px-2 py-1.5 text-[11px] font-medium"
                  style={{
                    borderRadius: style.radius,
                    background: i === 1 ? style.accent : 'transparent',
                    color: i === 1 ? '#fff' : 'rgba(255,255,255,0.7)',
                  }}
                >
                  {m}
                </div>
              ))}
            </div>

            {/* 主区 */}
            <div className="flex-1 p-3" style={{ background: style.surface }}>
              {/* 指标卡 */}
              <div className="mb-3 grid grid-cols-3 gap-2">
                {[1, 2, 3].map((i) => (
                  <div
                    key={i}
                    className="p-2"
                    style={{ borderRadius: style.radius, background: style.accentSoft }}
                  >
                    <div
                      className="h-1.5 w-8 rounded-full"
                      style={{ background: style.accent }}
                    />
                    <div className="mt-1.5 text-sm font-bold" style={{ color: style.accent }}>
                      {[128, 56, 92][i - 1]}
                    </div>
                  </div>
                ))}
              </div>

              {/* 表格行 */}
              <div className="space-y-1.5">
                <div
                  className="flex items-center gap-2 px-2 py-1.5"
                  style={{ borderRadius: style.radius, background: style.pageBg }}
                >
                  <div className="h-1.5 flex-1 rounded-full bg-gray-300" />
                  <div className="h-1.5 w-10 rounded-full bg-gray-300" />
                  <div
                    className="h-4 w-10 rounded text-[8px]"
                    style={{ background: style.accent }}
                  />
                </div>
                {[1, 2, 3].map((i) => (
                  <div
                    key={i}
                    className="flex items-center gap-2 px-2 py-1.5"
                    style={{ borderRadius: style.radius }}
                  >
                    <div className="h-1.5 flex-1 rounded-full bg-gray-200" />
                    <div className="h-1.5 w-10 rounded-full bg-gray-200" />
                    <div
                      className="h-4 w-10 rounded"
                      style={{ background: style.accentSoft }}
                    />
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>

        {/* 风格元信息 */}
        <div className="mt-3 flex flex-wrap gap-2">
          <MetaPill label="圆角" value={style.radius} />
          <MetaPill label="字体" value={style.font} />
        </div>
      </div>
    </div>
  );
}

function MetaPill({ label, value }: { label: string; value: string }) {
  return (
    <span className="inline-flex items-center gap-1 rounded-full bg-[var(--glass-bg)] border border-[var(--border-subtle)] px-2.5 py-1 text-[11px] text-[var(--text-secondary)]">
      <span className="text-[var(--text-tertiary)]">{label}</span>
      <span className="font-medium">{value}</span>
    </span>
  );
}

// 判断颜色明暗,决定文字用黑还是白
function isLight(hex: string): boolean {
  const m = hex.replace('#', '');
  if (m.length < 6) return false;
  const r = parseInt(m.slice(0, 2), 16);
  const g = parseInt(m.slice(2, 4), 16);
  const b = parseInt(m.slice(4, 6), 16);
  const lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255;
  return lum > 0.7;
}
