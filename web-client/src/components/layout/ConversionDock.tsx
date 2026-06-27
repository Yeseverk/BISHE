import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { cartCount } from '../../lib/cart';
import { trackEvent } from '../../lib/analytics';

const actions = [
  { to: '/custom', label: '定制', target: 'dock_custom', icon: 'M12 5v14m7-7H5' },
  { to: '/cart', label: '意向单', target: 'dock_cart', icon: 'M6.5 6.5h14l-1.4 8.2a2 2 0 0 1-2 1.7H9a2 2 0 0 1-2-1.6L5.2 3.8H3' },
  { to: '/account', label: '订单', target: 'dock_account', icon: 'M8 7h8M8 12h8M8 17h5M6 3h12a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2Z' },
];

export default function ConversionDock() {
  const [count, setCount] = useState(0);

  useEffect(() => {
    const sync = () => setCount(cartCount());
    sync();
    window.addEventListener('cart-updated', sync);
    window.addEventListener('storage', sync);
    return () => {
      window.removeEventListener('cart-updated', sync);
      window.removeEventListener('storage', sync);
    };
  }, []);

  return (
    <div className="pointer-events-none fixed right-5 top-1/2 z-40 hidden -translate-y-1/2 xl:block">
      <div className="pointer-events-auto flex w-[68px] flex-col items-stretch gap-2 rounded-2xl border border-slate-200 bg-white/[0.88] p-2 shadow-[0_24px_70px_rgba(16,24,40,0.14)] backdrop-blur-xl">
        <div className="rounded-xl border border-slate-200 bg-slate-50 px-2 py-2 text-center text-[10px] font-black uppercase tracking-[0.18em] text-slate-400">
          HangKai
        </div>
        {actions.map((action) => (
          <Link
            key={action.to}
            to={action.to}
            onClick={() => trackEvent({ eventType: 'CTA_CLICK', target: action.target })}
            className="relative flex h-[58px] flex-col items-center justify-center gap-1 rounded-xl border border-slate-200 bg-white px-1 text-[11px] font-bold text-slate-500 transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-700"
          >
            <svg className="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d={action.icon} />
            </svg>
            {action.label}
            {action.to === '/cart' && count > 0 && (
              <span className="absolute -right-1.5 -top-1.5 flex h-5 min-w-5 items-center justify-center rounded-full bg-slate-950 px-1 text-[11px] font-black text-white">
                {count}
              </span>
            )}
          </Link>
        ))}
      </div>
    </div>
  );
}
