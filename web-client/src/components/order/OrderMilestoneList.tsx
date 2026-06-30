import type { ServiceOrder } from '../../lib/services';
import GlassCard from '../ui/GlassCard';

interface OrderMilestoneListProps {
  order: ServiceOrder;
}

export default function OrderMilestoneList({ order }: OrderMilestoneListProps) {
  return (
    <GlassCard className="p-6">
      <h3 className="text-xl font-black text-white">交付节点</h3>
      <div className="mt-5 grid gap-3 md:grid-cols-2">
        {order.milestones.map((item, index) => {
          const done = index < Math.ceil(order.milestones.length * (order.progressPercent / 100));
          return (
            <div key={`${item}-${index}`} className="flex items-center gap-3 rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4">
              <span className={`flex h-7 w-7 items-center justify-center rounded-full text-xs font-black ${done ? 'bg-white text-black' : 'bg-white/[0.06] text-white/45'}`}>
                {index + 1}
              </span>
              <span className="text-sm font-bold text-white/72">{item}</span>
            </div>
          );
        })}
      </div>
    </GlassCard>
  );
}
