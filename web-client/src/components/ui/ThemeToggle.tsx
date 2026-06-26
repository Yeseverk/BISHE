import { useTheme } from '../../context/ThemeContext';

export default function ThemeToggle() {
  const { theme, toggleTheme } = useTheme();

  return (
    <button
      type="button"
      onClick={toggleTheme}
      className="hidden h-10 w-10 items-center justify-center rounded-xl border border-white/10 bg-white/[0.04] text-sm text-white/80 transition hover:bg-white/[0.08] md:flex"
      aria-label={theme === 'dark' ? '切换浅色预览' : '切换深色预览'}
      title={theme === 'dark' ? '浅色预览' : '深色预览'}
    >
      {theme === 'dark' ? 'Aa' : '◐'}
    </button>
  );
}
