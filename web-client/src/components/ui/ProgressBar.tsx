import { cn } from '../../lib/cn';

interface ProgressBarProps {
  value: number;
  className?: string;
  trackClassName?: string;
  barClassName?: string;
}

export default function ProgressBar({ value, className, trackClassName, barClassName }: ProgressBarProps) {
  const width = Math.min(100, Math.max(0, Number(value || 0)));

  return (
    <div className={cn('h-3 rounded-full bg-white/[0.06]', trackClassName, className)}>
      <div className={cn('h-full rounded-full bg-white', barClassName)} style={{ width: `${width}%` }} />
    </div>
  );
}
