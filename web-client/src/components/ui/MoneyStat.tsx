import { cn } from '../../lib/cn';

interface MoneyStatProps {
  label: string;
  value: number;
  highlight?: boolean;
  className?: string;
}

export default function MoneyStat({ label, value, highlight, className }: MoneyStatProps) {
  return (
    <div
      className={cn(
        highlight
          ? 'rounded-2xl border border-white/20 bg-white p-4 text-black'
          : 'rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4',
        className,
      )}
    >
      <div className={highlight ? 'text-xs font-bold text-black/50' : 'text-xs text-white/40'}>{label}</div>
      <div className={highlight ? 'mt-1 text-2xl font-black text-black' : 'mt-1 text-xl font-black text-white'}>
        ¥{Number(value || 0).toLocaleString('zh-CN')}
      </div>
    </div>
  );
}
