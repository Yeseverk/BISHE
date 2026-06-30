import { Link } from 'react-router-dom';
import { Button } from '../ui/Button';
import GlassCard from '../ui/GlassCard';

interface OrderLookupPanelProps {
  orderNo: string;
  loading: boolean;
  error: string;
  hasToken: boolean;
  onOrderNoChange: (value: string) => void;
  onQuery: () => void | Promise<void>;
}

export default function OrderLookupPanel({
  orderNo,
  loading,
  error,
  hasToken,
  onOrderNoChange,
  onQuery,
}: OrderLookupPanelProps) {
  return (
    <GlassCard className="h-max p-6 lg:sticky lg:top-24">
      <span className="badge">Order Tracking</span>
      <h1 className="mt-4 text-3xl font-black text-white">订单进度</h1>
      <p className="mt-2 text-sm leading-6 text-white/52">
        订单查询必须使用登录后的 `X-Student-Token`，后端会校验订单归属，避免订单信息泄露。
      </p>
      <div className="mt-6 space-y-3">
        <input
          className="field h-12 px-4"
          value={orderNo}
          onChange={(event) => onOrderNoChange(event.target.value)}
          onKeyDown={(event) => {
            if (event.key === 'Enter') {
              void onQuery();
            }
          }}
          placeholder="ORDER / LEAD 编号"
        />
        <Button block size="lg" onClick={() => void onQuery()} disabled={loading}>
          {loading ? '查询中...' : '查询订单'}
        </Button>
        {!hasToken && (
          <Link to="/account" className="block">
            <Button block variant="secondary">去登录</Button>
          </Link>
        )}
      </div>
      {error && (
        <div className="mt-4 rounded-xl border border-[var(--danger)]/30 bg-[var(--danger)]/10 p-3 text-sm text-[var(--danger)]">
          {error}
        </div>
      )}
    </GlassCard>
  );
}
