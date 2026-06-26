import type { HTMLAttributes, ReactNode } from 'react';
import { cn } from '../../lib/cn';

interface ContainerProps extends HTMLAttributes<HTMLDivElement> {
  children: ReactNode;
}

export default function Container({ children, className, ...rest }: ContainerProps) {
  return (
    <div className={cn('mx-auto w-[min(1240px,calc(100%-32px))]', className)} {...rest}>
      {children}
    </div>
  );
}
