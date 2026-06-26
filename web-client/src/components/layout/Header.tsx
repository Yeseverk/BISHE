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
    <header className="sticky top-0 z-50 border-b border-white/[0.06] bg-[#070a11]/82 backdrop-blur-xl">
      <div className="mx-auto flex h-16 w-[min(1240px,calc(100%-32px))] items-center justify-between">
        <Link to="/" className="flex items-center gap-3">
          <span className="flex h-9 w-9 items-center justify-center rounded-xl border border-white/10 bg-white/[0.06] text-sm font-black">
            HK
          </span>
          <span>
            <span className="block text-sm font-black tracking-tight text-white">{BRAND.name}</span>
            <span className="block text-[10px] font-semibold uppercase tracking-[0.24em] text-white/45">
              Code Market
            </span>
          </span>
        </Link>

        <nav className="hidden items-center gap-1 lg:flex">
          {NAV_LINKS.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) =>
                cn(
                  'rounded-xl px-3.5 py-2 text-sm font-semibold transition',
                  isActive ? 'bg-white/[0.08] text-white' : 'text-white/58 hover:bg-white/[0.05] hover:text-white',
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
            className="hidden h-10 items-center gap-2 rounded-xl border border-white/10 bg-white/[0.04] px-3 text-sm text-white/62 transition hover:bg-white/[0.08] 2xl:flex"
          >
            <span className="h-2 w-2 rounded-full bg-[var(--success)]" />
            搜索项目源码
          </Link>
          <ThemeToggle />
          <Link
            to="/cart"
            className="relative flex h-10 w-10 items-center justify-center rounded-xl border border-white/10 bg-white/[0.04] text-white/78 transition hover:bg-white/[0.08]"
            aria-label="意向单"
          >
            <svg className="h-5 w-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M6.5 6.5h14l-1.4 8.2a2 2 0 0 1-2 1.7H9a2 2 0 0 1-2-1.6L5.2 3.8H3" />
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M9 21a.7.7 0 1 0 0-1.4A.7.7 0 0 0 9 21Zm8 0a.7.7 0 1 0 0-1.4A.7.7 0 0 0 17 21Z" />
            </svg>
            {count > 0 && (
              <span className="absolute -right-1 -top-1 flex h-5 min-w-5 items-center justify-center rounded-full bg-white px-1 text-[11px] font-black text-black">
                {count}
              </span>
            )}
          </Link>
          <Link to="/account" className="btn-primary h-10 px-4 text-sm">
            {hasSession ? '用户中心' : '登录 / 注册'}
          </Link>
        </div>
      </div>
    </header>
  );
}
