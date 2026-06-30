import GlassCard from '../ui/GlassCard';

interface PaymentGuideProps {
  hint: string;
}

export default function PaymentGuide({ hint }: PaymentGuideProps) {
  return (
    <aside className="lg:sticky lg:top-24 lg:h-max">
      <GlassCard className="overflow-hidden p-0">
        <div className="border-b border-white/[0.08] bg-white/[0.04] p-6">
          <span className="badge">Manual Collection</span>
          <h2 className="mt-4 text-2xl font-black text-white">收款指引</h2>
          <p className="mt-2 text-sm leading-6 text-white/50">{hint}</p>
        </div>
        <div className="space-y-4 p-6">
          <GuideStep index="01" title="添加项目顾问微信" text="优先走微信沟通，顾问会发送对应收款码或转账方式。" />
          <GuideStep index="02" title="备注订单和支付单" text="备注里写订单号与支付单号，便于后台核对到账。" />
          <GuideStep index="03" title="等待后台确认" text="后台确认后会更新支付状态与订单进度，前端不伪造已支付。" />
        </div>
        <div className="border-t border-white/[0.08] p-6">
          <div className="rounded-3xl border border-white/[0.08] bg-black/25 p-5">
            <div className="text-xs font-bold uppercase tracking-[0.22em] text-white/36">Consultant</div>
            <div className="mt-2 text-2xl font-black text-white">HangKai PM</div>
            <div className="mt-1 text-sm text-white/48">微信号：付款前由顾问确认</div>
          </div>
        </div>
      </GlassCard>
    </aside>
  );
}

function GuideStep({ index, title, text }: { index: string; title: string; text: string }) {
  return (
    <div className="flex gap-4">
      <div className="flex h-9 w-9 flex-none items-center justify-center rounded-full bg-white text-xs font-black text-black">
        {index}
      </div>
      <div>
        <div className="font-black text-white">{title}</div>
        <div className="mt-1 text-sm leading-6 text-white/48">{text}</div>
      </div>
    </div>
  );
}
