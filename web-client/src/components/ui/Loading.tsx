import type { ReactNode } from 'react';

interface LoadingSpinnerProps {
  size?: 'sm' | 'md' | 'lg';
  className?: string;
}

const sizeMap = {
  sm: 'h-5 w-5',
  md: 'h-9 w-9',
  lg: 'h-12 w-12',
};

export function LoadingSpinner({ size = 'md', className = '' }: LoadingSpinnerProps) {
  return (
    <div className={`${sizeMap[size]} ${className}`}>
      <div className="h-full w-full animate-spin rounded-full border-2 border-[var(--brand-bg)] border-t-[var(--brand-primary)]" />
    </div>
  );
}

interface LoadingOverlayProps {
  message?: string;
}

export function LoadingOverlay({ message = '加载中...' }: LoadingOverlayProps) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/20 backdrop-blur-sm">
      <div className="glass rounded-3xl p-8 text-center">
        <LoadingSpinner size="lg" className="mx-auto" />
        <p className="mt-4 text-sm text-[var(--text-secondary)]">{message}</p>
      </div>
    </div>
  );
}

interface EmptyStateProps {
  title: string;
  description?: string;
  action?: ReactNode;
  image?: string;
}

export function EmptyState({ title, description, action, image = '/images/empty.svg' }: EmptyStateProps) {
  return (
    <div className="flex flex-col items-center justify-center py-12 text-center">
      <img src={image} alt="Empty" className="h-40 w-auto opacity-60" />
      <h3 className="mt-6 text-lg font-semibold text-[var(--text-primary)]">{title}</h3>
      {description && <p className="mt-2 max-w-sm text-sm text-[var(--text-secondary)]">{description}</p>}
      {action && <div className="mt-6">{action}</div>}
    </div>
  );
}

export default LoadingSpinner;
