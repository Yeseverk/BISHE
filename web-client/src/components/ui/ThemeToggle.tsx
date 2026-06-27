import { useTheme } from '../../context/ThemeContext';

export default function ThemeToggle() {
  const { theme, toggleTheme } = useTheme();

  return (
    <button
      type="button"
      onClick={toggleTheme}
      className="hidden h-10 w-10 items-center justify-center rounded-xl border border-slate-200 bg-white text-sm font-bold text-slate-600 shadow-sm transition hover:border-blue-200 hover:text-blue-700 md:flex"
      aria-label={theme === 'dark' ? '切换浅色预览' : '切换深色预览'}
      title={theme === 'dark' ? '浅色预览' : '深色预览'}
    >
      Aa
    </button>
  );
}
