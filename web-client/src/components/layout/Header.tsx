import { Link, NavLink } from 'react-router-dom';
import { useEffect, useState } from 'react';
import { BRAND, NAV_LINKS } from '../../lib/brand';
import { cartCount } from '../../lib/cart';
import { getStudentToken } from '../../lib/services';
import { cn } from '../../lib/cn';
import ThemeToggle from '../ui/ThemeToggle';
import SystemStatus from './SystemStatus';

export default function Header() {
  const [count, setCount] = useState(0);
  const [hasSession, setHasSession] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);

  useEffect(() => {
    const sync = () => {
      setCount(cartCount());
      setHasSession(Boolean(getStudentToken()));
    };
    sync();
    window.addEventListener('cart-updated', sync);
    window.addEventListener('storage', sync);
    return () => {
      window.removeEventListener('cart-updated', sync);
      window.removeEventListener('storage', sync);
    };
  }, []);

  return (
    <header className="sticky top-0 z-50 border-b border-slate-200/70 bg-white/[0.82] backdrop-blur-2xl">
      <div className="mx-auto flex h-16 w-[min(1240px,calc(100%-32px))] items-center justify-between">
        <Link to="/" className="flex items-center gap-3" onClick={() => setMenuOpen(false)}>
          <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-slate-950 text-sm font-black text-white shadow-[0_16px_34px_rgba(16,24,40,0.18)]">
            HK
          </span>
          <span>
            <span className="block text-sm font-black tracking-tight text-slate-950">{BRAND.name}</span>
            <span className="block text-[10px] font-semibold uppercase tracking-[0.24em] text-slate-400">
              Code Market
            </span>
          </span>
        </Link>

        <nav className="hidden items-center rounded-2xl border border-slate-200 bg-white/[0.72] p-1 shadow-sm lg:flex">
          {NAV_LINKS.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) =>
                cn(
                  'rounded-xl px-3.5 py-2 text-sm font-bold transition',
                  isActive ? 'bg-slate-950 text-white shadow-sm' : 'text-slate-500 hover:bg-slate-100 hover:text-slate-950',
                )
              }
            >
              {item.label}
            </NavLink>
          ))}
        </nav>

        <div className="flex items-center gap-2">
          <SystemStatus />
          <Link
            to="/projects"
            className="hidden h-10 items-center gap-2 rounded-xl border border-slate-200 bg-white px-3 text-sm font-bold text-slate-600 shadow-sm transition hover:border-blue-200 hover:text-blue-700 2xl:flex"
          >
            <span className="h-2 w-2 rounded-full bg-[var(--success)]" />
            搜索项目源码
          </Link>
          <ThemeToggle />
          <Link
            to="/cart"
            className="relative flex h-10 w-10 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-600 shadow-sm transition hover:border-blue-200 hover:text-blue-700"
            aria-label="意向单"
          >
            <svg className="h-5 w-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M6.5 6.5h14l-1.4 8.2a2 2 0 0 1-2 1.7H9a2 2 0 0 1-2-1.6L5.2 3.8H3" />
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M9 21a.7.7 0 1 0 0-1.4A.7.7 0 0 0 9 21Zm8 0a.7.7 0 1 0 0-1.4A.7.7 0 0 0 17 21Z" />
            </svg>
            {count > 0 && (
              <span className="absolute -right-1 -top-1 flex h-5 min-w-5 items-center justify-center rounded-full bg-slate-950 px-1 text-[11px] font-black text-white">
                {count}
              </span>
            )}
          </Link>
          <Link to="/account" className="btn-primary hidden h-10 px-4 text-sm sm:inline-flex">
            {hasSession ? '用户中心' : '登录 / 注册'}
          </Link>
          <button
            type="button"
            className="flex h-10 w-10 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-700 shadow-sm transition hover:bg-slate-50 lg:hidden"
            onClick={() => setMenuOpen((value) => !value)}
            aria-label="打开导航"
            aria-expanded={menuOpen}
          >
            <span className="grid gap-1.5">
              <span className={`block h-0.5 w-5 rounded-full bg-current transition ${menuOpen ? 'translate-y-2 rotate-45' : ''}`} />
              <span className={`block h-0.5 w-5 rounded-full bg-current transition ${menuOpen ? 'opacity-0' : ''}`} />
              <span className={`block h-0.5 w-5 rounded-full bg-current transition ${menuOpen ? '-translate-y-2 -rotate-45' : ''}`} />
            </span>
          </button>
        </div>
      </div>
      {menuOpen && (
        <div className="border-t border-slate-200 bg-white/[0.96] px-4 py-4 backdrop-blur-2xl lg:hidden">
          <nav className="mx-auto grid w-[min(520px,100%)] gap-2">
            {NAV_LINKS.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                onClick={() => setMenuOpen(false)}
                className={({ isActive }) =>
                  cn(
                    'rounded-2xl border px-4 py-3 text-sm font-bold transition',
                    isActive
                      ? 'border-slate-950 bg-slate-950 text-white'
                      : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50 hover:text-slate-950',
                  )
                }
              >
                {item.label}
              </NavLink>
            ))}
            <Link to="/account" onClick={() => setMenuOpen(false)} className="btn-primary mt-2 h-11 px-4 text-sm">
              {hasSession ? '用户中心' : '登录 / 注册'}
            </Link>
          </nav>
        </div>
      )}
    </header>
  );
}
