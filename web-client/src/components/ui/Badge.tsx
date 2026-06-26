import type { HTMLAttributes, ReactNode } from 'react';
import { cn } from '../../lib/cn';

type Tone = 'brand' | 'success' | 'warning' | 'error' | 'neutral';

const tones: Record<Tone, string> = {
  brand: 'bg-[var(--brand-bg)] text-[var(--brand-primary)] ring-[var(--brand-border)]',
  success: 'bg-[var(--success-bg)] text-[var(--success)] ring-[var(--success)]',
  warning: 'bg-[var(--warning-bg)] text-[var(--warning)] ring-[var(--warning)]',
  error: 'bg-[var(--error-bg)] text-[var(--error)] ring-[var(--error)]',
  neutral: 'bg-[var(--border-subtle)] text-[var(--text-secondary)] ring-[var(--border-default)]',
};

interface BadgeProps extends HTMLAttributes<HTMLSpanElement> {
  tone?: Tone;
  children: ReactNode;
}

export function Badge({ tone = 'brand', className, children, ...rest }: BadgeProps) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-xs font-semibold ring-1 ring-inset',
        tones[tone],
        className,
      )}
      {...rest}
    >
      {children}
    </span>
  );
}
