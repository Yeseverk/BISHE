import type { ServiceOrder } from '../../lib/services';
import GlassCard from '../ui/GlassCard';
import MoneyStat from '../ui/MoneyStat';

interface PaymentOrderSummaryProps {
  order: ServiceOrder;
  payAmount: number;
}

export default function PaymentOrderSummary({ order, payAmount }: PaymentOrderSummaryProps) {
  return (
    <GlassCard className="mt-8 p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="text-sm text-white/38">{order.id}</div>
          <h2 className="mt-2 text-2xl font-black text-white">{order.title}</h2>
          <div className="mt-2 text-sm text-white/46">
            {order.currentStage} / {order.status}
          </div>
        </div>
        <span className="badge">Order</span>
      </div>

      <div className="mt-6 grid gap-3 sm:grid-cols-3">
        <MoneyStat label="项目总额" value={order.totalAmount} />
        <MoneyStat label="已支付" value={order.paidAmount} />
        <MoneyStat label="本次应付" value={payAmount} highlight />
      </div>
    </GlassCard>
  );
}
