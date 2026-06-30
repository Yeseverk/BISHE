import { Link } from 'react-router-dom';
import type { ServiceOrder } from '../../lib/services';
import { Button } from '../ui/Button';
import GlassCard from '../ui/GlassCard';
import MoneyStat from '../ui/MoneyStat';
import ProgressBar from '../ui/ProgressBar';

interface OrderSummaryCardProps {
  order: ServiceOrder;
}

export default function OrderSummaryCard({ order }: OrderSummaryCardProps) {
  return (
    <GlassCard className="p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="text-sm text-white/38">{order.id}</div>
          <h2 className="mt-2 text-2xl font-black text-white">{order.title}</h2>
          <div className="mt-2 text-sm text-white/46">{order.currentStage} · {order.status}</div>
        </div>
        <Link to="/payment" state={{ order }}>
          <Button disabled={order.unpaidAmount <= 0}>创建支付单</Button>
        </Link>
      </div>

      <div className="mt-6">
        <div className="mb-2 flex items-center justify-between text-sm">
          <span className="text-white/50">项目进度</span>
          <span className="font-black text-white">{order.progressPercent}%</span>
        </div>
        <ProgressBar value={order.progressPercent} />
      </div>

      <div className="mt-6 grid gap-3 sm:grid-cols-3">
        <MoneyStat label="项目总额" value={order.totalAmount} />
        <MoneyStat label="已支付" value={order.paidAmount} />
        <MoneyStat label="待支付" value={order.unpaidAmount} />
      </div>
    </GlassCard>
  );
}
