import { Link } from 'react-router-dom';
import type { Payment, ServiceOrder } from '../../lib/services';
import { Button } from '../ui/Button';
import GlassCard from '../ui/GlassCard';

interface PaymentResultCardProps {
  payment: Payment;
  order: ServiceOrder;
  channelLabel: string;
}

export default function PaymentResultCard({ payment, order, channelLabel }: PaymentResultCardProps) {
  return (
    <GlassCard className="mt-6 p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <span className="eyebrow">Payment Created</span>
          <h3 className="mt-3 text-2xl font-black text-white">支付单已创建，等待人工确认</h3>
          <p className="mt-2 text-sm leading-6 text-white/50">
            请按右侧指引完成转账，并把订单号和支付单号发给顾问。
          </p>
        </div>
        <span className="badge">{payment.status}</span>
      </div>

      <div className="mt-6 grid gap-3 md:grid-cols-2">
        <Info label="订单号" value={order.id} />
        <Info label="支付单号" value={payment.id} />
        <Info label="收款方式" value={channelLabel} />
        <Info label="付款类型" value={payment.paymentType} />
        <Info label="金额" value={`¥${Number(payment.amount || 0).toLocaleString('zh-CN')}`} />
        <Info label="创建时间" value={payment.createdAt || '以后端返回为准'} />
      </div>

      <div className="mt-6 flex flex-wrap gap-3">
        <Link to="/orders" state={{ orderId: order.id }}>
          <Button variant="secondary">返回订单进度</Button>
        </Link>
        <Link to="/account">
          <Button variant="soft">打开用户中心</Button>
        </Link>
      </div>
    </GlassCard>
  );
}

function Info({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4">
      <div className="text-xs text-white/38">{label}</div>
      <div className="mt-1 break-all text-sm font-bold text-white/78">{value}</div>
    </div>
  );
}
