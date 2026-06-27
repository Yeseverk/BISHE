import { useEffect, useState } from 'react';
import { fetchPublicHealth } from '../../lib/services';

type Status = 'checking' | 'online' | 'degraded' | 'offline';

export default function SystemStatus() {
  const [status, setStatus] = useState<Status>('checking');

  useEffect(() => {
    let alive = true;

    fetchPublicHealth()
      .then((health) => {
        if (!alive) return;
        setStatus(health.status === 'UP' ? 'online' : 'degraded');
      })
      .catch(() => {
        if (!alive) return;
        setStatus('offline');
      });

    return () => {
      alive = false;
    };
  }, []);

  const online = status === 'online';
  const label = online ? '服务在线' : status === 'checking' ? '连接中' : '服务待确认';

  return (
    <div
      className={`hidden h-10 items-center gap-2 rounded-xl border px-3 text-sm transition xl:flex ${
        online
          ? 'border-[var(--success)]/25 bg-[var(--success)]/10 text-[var(--success)]'
          : 'border-slate-200 bg-white text-slate-500 shadow-sm'
      }`}
      title={status === 'offline' ? '服务状态暂未确认，提交需求或查询订单时会给出明确反馈' : label}
    >
      <span className={`h-2 w-2 rounded-full ${online ? 'bg-[var(--success)]' : 'bg-slate-300'}`} />
      {label}
    </div>
  );
}
