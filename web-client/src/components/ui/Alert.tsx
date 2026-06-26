import { cn } from '../../lib/cn';

type AlertType = 'info' | 'success' | 'warning' | 'error';

interface AlertProps {
  type?: AlertType;
  title?: string;
  message: string;
  className?: string;
}

const typeStyles: Record<AlertType, string> = {
  info: 'bg-[var(--info-bg)] border-[var(--brand-border)] text-[var(--brand-primary)]',
  success: 'bg-[var(--success-bg)] border-[var(--success)] text-[var(--success)]',
  warning: 'bg-[var(--warning-bg)] border-[var(--warning)] text-[var(--warning)]',
  error: 'bg-[var(--error-bg)] border-[var(--error)] text-[var(--error)]',
};

const typeIcons: Record<AlertType, string> = {
  info: 'i',
  success: '✓',
  warning: '!',
  error: '×',
};

export function Alert({ type = 'info', title, message, className }: AlertProps) {
  return (
    <div
      className={cn(
        'flex items-start gap-3 rounded-2xl border p-4',
        typeStyles[type],
        className
      )}
    >
      <span className="flex-none text-lg">{typeIcons[type]}</span>
      <div className="flex-1">
        {title && <div className="font-semibold">{title}</div>}
        <div className={cn('text-sm', title && 'mt-1')}>{message}</div>
      </div>
    </div>
  );
}

export default Alert;
