import {
  channelOptions,
  typeOptions,
  type PaymentChannel,
  type PaymentType,
} from '../../hooks/usePaymentFlow';
import GlassCard from '../ui/GlassCard';

interface PaymentSetupCardProps {
  channel: PaymentChannel;
  paymentType: PaymentType;
  onChannelChange: (value: PaymentChannel) => void;
  onPaymentTypeChange: (value: PaymentType) => void;
}

export default function PaymentSetupCard({
  channel,
  paymentType,
  onChannelChange,
  onPaymentTypeChange,
}: PaymentSetupCardProps) {
  return (
    <GlassCard className="mt-6 p-6">
      <h3 className="text-xl font-black text-white">付款配置</h3>
      <div className="mt-5 grid gap-5 lg:grid-cols-2">
        <div>
          <label className="text-xs font-bold uppercase tracking-[0.22em] text-white/36">付款类型</label>
          <div className="mt-3 grid gap-2">
            {typeOptions.map((option) => (
              <Segment
                key={option.value}
                active={paymentType === option.value}
                onClick={() => onPaymentTypeChange(option.value)}
                title={option.label}
              />
            ))}
          </div>
        </div>
        <div>
          <label className="text-xs font-bold uppercase tracking-[0.22em] text-white/36">收款方式</label>
          <div className="mt-3 grid gap-2">
            {channelOptions.map((option) => (
              <Segment
                key={option.value}
                active={channel === option.value}
                onClick={() => onChannelChange(option.value)}
                title={option.label}
                subtitle={option.hint}
              />
            ))}
          </div>
        </div>
      </div>
    </GlassCard>
  );
}

function Segment({
  active,
  onClick,
  title,
  subtitle,
}: {
  active: boolean;
  onClick: () => void;
  title: string;
  subtitle?: string;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`rounded-2xl border p-4 text-left transition ${
        active ? 'border-white bg-white text-black' : 'border-white/[0.08] bg-white/[0.035] text-white hover:border-white/25'
      }`}
    >
      <div className="font-black">{title}</div>
      {subtitle && <div className={active ? 'mt-1 text-xs text-black/54' : 'mt-1 text-xs text-white/42'}>{subtitle}</div>}
    </button>
  );
}
