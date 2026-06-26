import type { HTMLAttributes, ReactNode } from 'react';
import { cn } from '../../lib/cn';

interface GlassCardProps extends HTMLAttributes<HTMLDivElement> {
  solid?: boolean;
  hover?: boolean;
  children: ReactNode;
}

export function GlassCard({ solid, hover, className, children, ...rest }: GlassCardProps) {
  return (
    <div
      className={cn(
        solid ? 'market-panel-solid' : 'market-panel',
        'rounded-[22px]',
        hover && 'transition duration-200 hover:-translate-y-1 hover:border-white/20',
        className,
      )}
      {...rest}
    >
      {children}
    </div>
  );
}

export default GlassCard;
