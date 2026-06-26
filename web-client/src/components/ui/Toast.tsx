// Toast 通知组件

import { useEffect, useState } from 'react';
import { cn } from '../../lib/cn';

export type ToastType = 'success' | 'error' | 'info' | 'warning';

interface ToastProps {
  message: string;
  type?: ToastType;
  duration?: number;
  onClose?: () => void;
}

const typeStyles: Record<ToastType, string> = {
  success: 'bg-[var(--success)] text-white',
  error: 'bg-[var(--error)] text-white',
  info: 'bg-[var(--brand-primary)] text-white',
  warning: 'bg-[var(--warning)] text-white',
};

const typeIcons: Record<ToastType, string> = {
  success: '✓',
  error: '×',
  info: 'i',
  warning: '!',
};

export function Toast({ message, type = 'info', duration = 3000, onClose }: ToastProps) {
  const [visible, setVisible] = useState(true);

  useEffect(() => {
    const timer = setTimeout(() => {
      setVisible(false);
      setTimeout(() => onClose?.(), 300);
    }, duration);

    return () => clearTimeout(timer);
  }, [duration, onClose]);

  if (!visible) return null;

  return (
    <div
      className={cn(
        'fixed bottom-8 left-1/2 z-50 flex -translate-x-1/2 items-center gap-3 rounded-2xl px-5 py-3 shadow-lift backdrop-blur-sm transition-all',
        typeStyles[type],
        visible ? 'animate-fade-up opacity-100' : 'opacity-0 translate-y-2'
      )}
    >
      <span className="text-lg font-semibold">{typeIcons[type]}</span>
      <span className="text-sm font-medium">{message}</span>
    </div>
  );
}

// Toast 管理器
let toastId = 0;

export const toast = {
  success: (message: string) => {
    // 这是简化版，实际需要配合状态管理
    console.log('Toast:', message);
  },
  error: (message: string) => {
    console.error('Toast:', message);
  },
  info: (message: string) => {
    console.info('Toast:', message);
  },
  warning: (message: string) => {
    console.warn('Toast:', message);
  },
};

export default Toast;
