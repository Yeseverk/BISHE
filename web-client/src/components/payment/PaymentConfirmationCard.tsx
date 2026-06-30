import type { PaymentCheckKey, PaymentChecks } from '../../hooks/usePaymentFlow';
import { Button } from '../ui/Button';
import GlassCard from '../ui/GlassCard';

interface PaymentConfirmationCardProps {
  checks: PaymentChecks;
  error: string;
  payAmount: number;
  canCreate: boolean;
  submitting: boolean;
  onCheckChange: (key: PaymentCheckKey, value: boolean) => void;
  onCreatePayment: () => void | Promise<void>;
}

export default function PaymentConfirmationCard({
  checks,
  error,
  payAmount,
  canCreate,
  submitting,
  onCheckChange,
  onCreatePayment,
}: PaymentConfirmationCardProps) {
  return (
    <GlassCard className="mt-6 p-6">
      <h3 className="text-xl font-black text-white">支付前确认</h3>
      <div className="mt-5 space-y-3">
        <CheckLine
          checked={checks.scope}
          onChange={(value) => onCheckChange('scope', value)}
          text="我已确认项目功能、交付物、技术栈和验收边界"
        />
        <CheckLine
          checked={checks.change}
          onChange={(value) => onCheckChange('change', value)}
          text="我了解新增功能、重构或学校临时变更需要重新评估"
        />
        <CheckLine
          checked={checks.manual}
          onChange={(value) => onCheckChange('manual', value)}
          text="我了解付款后需要顾问人工确认到账，订单状态以后台为准"
        />
      </div>

      {error && (
        <div className="mt-5 rounded-2xl border border-[var(--danger)]/30 bg-[var(--danger)]/10 p-4 text-sm text-[var(--danger)]">
          {error}
        </div>
      )}

      <Button block size="lg" className="mt-6" disabled={!canCreate} onClick={() => void onCreatePayment()}>
        {submitting ? '正在创建支付单...' : `创建支付单 ¥${payAmount.toLocaleString('zh-CN')}`}
      </Button>
    </GlassCard>
  );
}

function CheckLine({
  checked,
  onChange,
  text,
}: {
  checked: boolean;
  onChange: (value: boolean) => void;
  text: string;
}) {
  return (
    <button
      type="button"
      onClick={() => onChange(!checked)}
      className="flex w-full items-center gap-3 rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4 text-left transition hover:border-white/25"
    >
      <span
        className={`flex h-5 w-5 flex-none items-center justify-center rounded-md border text-xs ${
          checked ? 'border-white bg-white text-black' : 'border-white/20 text-transparent'
        }`}
      >
        ✓
      </span>
      <span className="text-sm font-medium text-white/68">{text}</span>
    </button>
  );
}
