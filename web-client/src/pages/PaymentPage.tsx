import { useMemo, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import Container from '../components/ui/Container';
import GlassCard from '../components/ui/GlassCard';
import { Button } from '../components/ui/Button';
import { createPayment, type Payment, type ServiceOrder } from '../lib/services';
import { trackEvent } from '../lib/analytics';

type PaymentChannel = 'WECHAT' | 'ALIPAY' | 'BANK';
type PaymentType = 'deposit' | 'final_payment' | 'consulting' | 'extra';

const channelOptions: Array<{ value: PaymentChannel; label: string; hint: string }> = [
  { value: 'WECHAT', label: '微信转账', hint: '推荐：添加顾问后按备注转账' },
  { value: 'ALIPAY', label: '支付宝转账', hint: '适合无法使用微信的客户' },
  { value: 'BANK', label: '银行卡转账', hint: '大额或企业付款可用' },
];

const typeOptions: Array<{ value: PaymentType; label: string }> = [
  { value: 'deposit', label: '项目定金' },
  { value: 'final_payment', label: '尾款结算' },
  { value: 'extra', label: '增补需求' },
  { value: 'consulting', label: '咨询服务' },
];

export default function PaymentPage() {
  const location = useLocation();
  const order = (location.state as { order?: ServiceOrder } | null)?.order;

  const [checks, setChecks] = useState({ scope: false, change: false, manual: false });
  const [channel, setChannel] = useState<PaymentChannel>('WECHAT');
  const [paymentType, setPaymentType] = useState<PaymentType>('deposit');
  const [payment, setPayment] = useState<Payment | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const payAmount = Number(order?.unpaidAmount || 0);
  const allChecked = checks.scope && checks.change && checks.manual;
  const canCreate = Boolean(order && payAmount > 0 && allChecked && !submitting);

  const selectedChannel = useMemo(
    () => channelOptions.find((item) => item.value === channel) ?? channelOptions[0],
    [channel],
  );

  async function handleCreatePayment() {
    if (!order || !canCreate) {
      return;
    }
    setSubmitting(true);
    setError('');
    try {
      const result = await createPayment({
        orderId: order.id,
        paymentType,
        channel,
        amount: payAmount,
      });
      trackEvent({ eventType: 'PAYMENT_START', target: channel, detail: result.id });
      setPayment(result);
    } catch (err) {
      setError(err instanceof Error ? err.message : '支付单创建失败，请稍后重试');
    } finally {
      setSubmitting(false);
    }
  }

  if (!order) {
    return (
      <div className="py-10 sm:py-14">
        <Container className="max-w-2xl">
          <GlassCard className="p-10 text-center">
            <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-white/[0.06]">
              <CreditCardIcon className="h-7 w-7 text-white" />
            </div>
            <span className="eyebrow mt-6 inline-flex">Payment</span>
            <h1 className="mt-4 text-3xl font-black text-white">先选择要支付的订单</h1>
            <p className="mx-auto mt-3 max-w-md text-sm leading-6 text-white/52">
              支付页必须从订单详情进入，前端会携带后端订单对象并创建真实支付单。
            </p>
            <Link to="/orders">
              <Button size="lg" className="mt-7">
                去订单查询
              </Button>
            </Link>
          </GlassCard>
        </Container>
      </div>
    );
  }

  return (
    <div className="py-10 sm:py-14">
      <Container>
        <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_420px]">
          <section>
            <span className="eyebrow">Secure Checkout</span>
            <h1 className="mt-4 max-w-3xl text-4xl font-black tracking-tight text-white sm:text-5xl">
              创建支付单后，由顾问人工确认到账
            </h1>
            <p className="mt-4 max-w-2xl text-sm leading-7 text-white/54">
              当前微信 / 支付宝商户还未完全开通，因此前端只负责创建后端支付单，不做虚假成功态。到账确认由后台人工处理，订单状态以服务端为准。
            </p>

            <GlassCard className="mt-8 p-6">
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <div className="text-sm text-white/38">{order.id}</div>
                  <h2 className="mt-2 text-2xl font-black text-white">{order.title}</h2>
                  <div className="mt-2 text-sm text-white/46">
                    {order.currentStage} / {order.status}
                  </div>
                </div>
                <span className="badge">Order</span>
              </div>

              <div className="mt-6 grid gap-3 sm:grid-cols-3">
                <Money label="项目总额" value={order.totalAmount} />
                <Money label="已支付" value={order.paidAmount} />
                <Money label="本次应付" value={payAmount} highlight />
              </div>
            </GlassCard>

            {!payment && (
              <GlassCard className="mt-6 p-6">
                <h3 className="text-xl font-black text-white">付款配置</h3>
                <div className="mt-5 grid gap-5 lg:grid-cols-2">
                  <div>
                    <label className="text-xs font-bold uppercase tracking-[0.22em] text-white/36">付款类型</label>
                    <div className="mt-3 grid gap-2">
                      {typeOptions.map((option) => (
                        <Segment
                          key={option.value}
                          active={paymentType === option.value}
                          onClick={() => setPaymentType(option.value)}
                          title={option.label}
                        />
                      ))}
                    </div>
                  </div>
                  <div>
                    <label className="text-xs font-bold uppercase tracking-[0.22em] text-white/36">收款方式</label>
                    <div className="mt-3 grid gap-2">
                      {channelOptions.map((option) => (
                        <Segment
                          key={option.value}
                          active={channel === option.value}
                          onClick={() => setChannel(option.value)}
                          title={option.label}
                          subtitle={option.hint}
                        />
                      ))}
                    </div>
                  </div>
                </div>
              </GlassCard>
            )}

            {!payment ? (
              <GlassCard className="mt-6 p-6">
                <h3 className="text-xl font-black text-white">支付前确认</h3>
                <div className="mt-5 space-y-3">
                  <CheckLine
                    checked={checks.scope}
                    onChange={(value) => setChecks((current) => ({ ...current, scope: value }))}
                    text="我已确认项目功能、交付物、技术栈和验收边界"
                  />
                  <CheckLine
                    checked={checks.change}
                    onChange={(value) => setChecks((current) => ({ ...current, change: value }))}
                    text="我了解新增功能、重构或学校临时变更需要重新评估"
                  />
                  <CheckLine
                    checked={checks.manual}
                    onChange={(value) => setChecks((current) => ({ ...current, manual: value }))}
                    text="我了解付款后需要顾问人工确认到账，订单状态以后台为准"
                  />
                </div>

                {error && (
                  <div className="mt-5 rounded-2xl border border-[var(--danger)]/30 bg-[var(--danger)]/10 p-4 text-sm text-[var(--danger)]">
                    {error}
                  </div>
                )}

                <Button block size="lg" className="mt-6" disabled={!canCreate} onClick={handleCreatePayment}>
                  {submitting ? '正在创建支付单...' : `创建支付单 ¥${payAmount.toLocaleString('zh-CN')}`}
                </Button>
              </GlassCard>
            ) : (
              <PaymentResult payment={payment} order={order} channelLabel={selectedChannel.label} />
            )}
          </section>

          <aside className="lg:sticky lg:top-24 lg:h-max">
            <GlassCard className="overflow-hidden p-0">
              <div className="border-b border-white/[0.08] bg-white/[0.04] p-6">
                <span className="badge">Manual Collection</span>
                <h2 className="mt-4 text-2xl font-black text-white">收款指引</h2>
                <p className="mt-2 text-sm leading-6 text-white/50">{selectedChannel.hint}</p>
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
        </div>
      </Container>
    </div>
  );
}

function PaymentResult({
  payment,
  order,
  channelLabel,
}: {
  payment: Payment;
  order: ServiceOrder;
  channelLabel: string;
}) {
  return (
    <GlassCard className="mt-6 p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <span className="eyebrow">Payment Created</span>
          <h3 className="mt-3 text-2xl font-black text-white">支付单已创建，等待人工确认</h3>
          <p className="mt-2 text-sm leading-6 text-white/50">
            请按右侧指引完成转账，并把订单号和支付单号发给顾问。
          </p>
        </div>
        <span className="badge">{payment.status}</span>
      </div>

      <div className="mt-6 grid gap-3 md:grid-cols-2">
        <Info label="订单号" value={order.id} />
        <Info label="支付单号" value={payment.id} />
        <Info label="收款方式" value={channelLabel} />
        <Info label="付款类型" value={payment.paymentType} />
        <Info label="金额" value={`¥${Number(payment.amount || 0).toLocaleString('zh-CN')}`} />
        <Info label="创建时间" value={payment.createdAt || '以后端返回为准'} />
      </div>

      <div className="mt-6 flex flex-wrap gap-3">
        <Link to="/orders" state={{ orderId: order.id }}>
          <Button variant="secondary">返回订单进度</Button>
        </Link>
        <Link to="/account">
          <Button variant="soft">打开用户中心</Button>
        </Link>
      </div>
    </GlassCard>
  );
}

function Money({ label, value, highlight }: { label: string; value: number; highlight?: boolean }) {
  return (
    <div className={highlight ? 'rounded-2xl border border-white/20 bg-white p-4 text-black' : 'rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4'}>
      <div className={highlight ? 'text-xs font-bold text-black/50' : 'text-xs text-white/40'}>{label}</div>
      <div className={highlight ? 'mt-1 text-2xl font-black text-black' : 'mt-1 text-xl font-black text-white'}>
        ¥{Number(value || 0).toLocaleString('zh-CN')}
      </div>
    </div>
  );
}

function Segment({
  active,
  onClick,
  title,
  subtitle,
}: {
  active: boolean;
  onClick: () => void;
  title: string;
  subtitle?: string;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`rounded-2xl border p-4 text-left transition ${
        active ? 'border-white bg-white text-black' : 'border-white/[0.08] bg-white/[0.035] text-white hover:border-white/25'
      }`}
    >
      <div className="font-black">{title}</div>
      {subtitle && <div className={active ? 'mt-1 text-xs text-black/54' : 'mt-1 text-xs text-white/42'}>{subtitle}</div>}
    </button>
  );
}

function CheckLine({
  checked,
  onChange,
  text,
}: {
  checked: boolean;
  onChange: (value: boolean) => void;
  text: string;
}) {
  return (
    <button
      type="button"
      onClick={() => onChange(!checked)}
      className="flex w-full items-center gap-3 rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4 text-left transition hover:border-white/25"
    >
      <span
        className={`flex h-5 w-5 flex-none items-center justify-center rounded-md border text-xs ${
          checked ? 'border-white bg-white text-black' : 'border-white/20 text-transparent'
        }`}
      >
        ✓
      </span>
      <span className="text-sm font-medium text-white/68">{text}</span>
    </button>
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

function Info({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4">
      <div className="text-xs text-white/38">{label}</div>
      <div className="mt-1 break-all text-sm font-bold text-white/78">{value}</div>
    </div>
  );
}

function CreditCardIcon({ className }: { className?: string }) {
  return (
    <svg className={className} fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M3 10h18M7 15h1m4 0h1m-7 4h12a3 3 0 0 0 3-3V8a3 3 0 0 0-3-3H6a3 3 0 0 0-3 3v8a3 3 0 0 0 3 3Z" />
    </svg>
  );
}
