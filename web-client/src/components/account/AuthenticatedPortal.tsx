import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import GlassCard from '../ui/GlassCard';
import { Button } from '../ui/Button';
import type { PortalData } from '../../lib/services';

interface AuthenticatedPortalProps {
  portal: PortalData;
  loading: boolean;
  onRefresh: () => void;
  onLogout: () => void;
}

export default function AuthenticatedPortal({
  portal,
  loading,
  onRefresh,
  onLogout,
}: AuthenticatedPortalProps) {
  const latestOrder = portal.orders[0];

  return (
    <section className="space-y-6">
      <GlassCard className="overflow-hidden p-0">
        <div className="grid gap-0 lg:grid-cols-[minmax(0,1fr)_360px]">
          <div className="p-7 lg:p-9">
            <span className="eyebrow">Student Account</span>
            <div className="mt-5 flex flex-wrap items-start justify-between gap-5">
              <div>
                <h1 className="text-4xl font-black leading-tight text-slate-950">
                  {portal.account.displayName || '学生用户'}，欢迎回来
                </h1>
                <p className="mt-3 max-w-2xl text-sm leading-7 text-slate-600">
                  当前账户 {portal.account.contact}。这里展示的是后端按 X-Student-Token 聚合回来的真实需求、订单、付款、交付资料和售后状态。
                </p>
              </div>
              <div className="flex flex-wrap gap-3">
                <Button variant="secondary" onClick={onRefresh} disabled={loading}>
                  {loading ? '刷新中...' : '刷新数据'}
                </Button>
                <Button variant="soft" onClick={onLogout}>退出登录</Button>
              </div>
            </div>

            <div className="mt-7 grid gap-3 sm:grid-cols-5">
              <Stat label="需求" value={portal.stats.leads} />
              <Stat label="订单" value={portal.stats.orders} />
              <Stat label="已支付" value={portal.stats.paidPayments} />
              <Stat label="资料" value={portal.stats.files} />
              <Stat label="售后" value={portal.stats.tickets} />
            </div>
          </div>

          <div className="border-t border-slate-200 bg-slate-50 p-5 lg:border-l lg:border-t-0">
            <LatestStageCard order={latestOrder} />
          </div>
        </div>
      </GlassCard>

      <div className="grid gap-6 xl:grid-cols-[1.15fr_0.85fr]">
        <DataSection title="我的订单" eyebrow="Orders">
          {portal.orders.length === 0 ? (
            <EmptyState text="暂无订单。提交需求后，顾问确认报价并创建订单，这里会自动出现。" />
          ) : (
            portal.orders.map((order) => <OrderRow key={order.id} order={order} />)
          )}
        </DataSection>

        <DataSection title="提醒" eyebrow="Notices">
          {portal.notices.length === 0 ? (
            <EmptyState text="暂无提醒" />
          ) : (
            portal.notices.map((notice) => (
              <div key={`${notice.type}-${notice.title}`} className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
                <div className="flex items-center justify-between gap-3">
                  <div className="text-sm font-black text-slate-950">{notice.title}</div>
                  <span className="badge">{notice.tone || notice.type}</span>
                </div>
                <p className="mt-2 text-sm leading-6 text-slate-600">{notice.content}</p>
                {notice.action && <div className="mt-3 text-xs font-black text-blue-700">{notice.action}</div>}
              </div>
            ))
          )}
        </DataSection>
      </div>

      <div className="grid gap-6 xl:grid-cols-3">
        <PaymentSection payments={portal.payments} />
        <FileSection files={portal.files} />
        <TicketSection tickets={portal.tickets} />
      </div>

      <DataSection title="需求记录" eyebrow="Leads">
        {portal.leads.length === 0 ? (
          <EmptyState text="暂无需求记录" />
        ) : (
          <div className="grid gap-3 md:grid-cols-2">
            {portal.leads.map((lead) => (
              <div key={lead.id} className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
                <div className="font-black text-slate-950">{lead.title}</div>
                <div className="mt-1 text-sm text-slate-500">{lead.id} / {lead.status}</div>
                <p className="mt-3 text-sm leading-6 text-slate-600">{lead.summary}</p>
              </div>
            ))}
          </div>
        )}
      </DataSection>
    </section>
  );
}

function LatestStageCard({ order }: { order?: PortalData['orders'][number] }) {
  return (
    <div className="h-full rounded-[22px] border border-slate-200 bg-white p-5 shadow-sm">
      <div className="text-xs font-black uppercase text-slate-400">Latest Stage</div>
      {order ? (
        <>
          <h2 className="mt-4 text-xl font-black leading-7 text-slate-950">{order.title}</h2>
          <p className="mt-2 text-sm text-slate-500">{order.currentStage} / {order.status}</p>
          <div className="mt-6 h-2 rounded-full bg-slate-100">
            <div
              className="h-2 rounded-full bg-gradient-to-r from-blue-700 to-teal-500"
              style={{ width: `${Math.max(0, Math.min(100, order.progressPercent))}%` }}
            />
          </div>
          <div className="mt-3 text-sm font-black text-slate-950">{order.progressPercent}%</div>
        </>
      ) : (
        <p className="mt-4 text-sm leading-6 text-slate-500">暂无订单。提交需求并由顾问确认后，这里会出现最新进度。</p>
      )}
    </div>
  );
}

function PaymentSection({ payments }: { payments: PortalData['payments'] }) {
  return (
    <DataSection title="支付单" eyebrow="Payments">
      {payments.length === 0 ? (
        <EmptyState text="暂无支付单" />
      ) : (
        payments.slice(0, 4).map((payment) => (
          <div key={payment.id} className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
            <div className="flex items-start justify-between gap-3">
              <div className="min-w-0">
                <div className="truncate text-sm font-black text-slate-950">{payment.id}</div>
                <div className="mt-1 text-xs text-slate-500">{payment.channel} / {payment.paymentType}</div>
              </div>
              <div className="text-right">
                <div className="text-sm font-black text-slate-950">{formatMoney(payment.amount)}</div>
                <div className="mt-1 text-xs text-slate-400">{payment.status}</div>
              </div>
            </div>
          </div>
        ))
      )}
    </DataSection>
  );
}

function FileSection({ files }: { files: PortalData['files'] }) {
  return (
    <DataSection title="交付资料" eyebrow="Files">
      {files.length === 0 ? (
        <EmptyState text="暂无交付资料" />
      ) : (
        files.slice(0, 4).map((file) => (
          <div key={file.id} className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
            <div className="font-black text-slate-950">{file.fileName}</div>
            <div className="mt-1 text-xs text-slate-500">{file.stage} / {file.uploadedBy}</div>
          </div>
        ))
      )}
    </DataSection>
  );
}

function TicketSection({ tickets }: { tickets: PortalData['tickets'] }) {
  return (
    <DataSection title="售后工单" eyebrow="Tickets">
      {tickets.length === 0 ? (
        <EmptyState text="暂无售后工单" />
      ) : (
        tickets.slice(0, 4).map((ticket) => (
          <div key={ticket.id} className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
            <div className="font-black text-slate-950">{ticket.title}</div>
            <div className="mt-1 text-xs text-slate-500">{ticket.category} / {ticket.status}</div>
          </div>
        ))
      )}
    </DataSection>
  );
}

function DataSection({ eyebrow, title, children }: { eyebrow: string; title: string; children: ReactNode }) {
  return (
    <GlassCard className="p-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <span className="eyebrow">{eyebrow}</span>
          <h2 className="mt-4 text-2xl font-black text-slate-950">{title}</h2>
        </div>
      </div>
      <div className="mt-5 space-y-3">{children}</div>
    </GlassCard>
  );
}

function OrderRow({ order }: { order: PortalData['orders'][number] }) {
  return (
    <Link to="/orders" state={{ orderId: order.id }} className="block rounded-2xl border border-slate-200 bg-slate-50 p-4 transition hover:border-blue-200 hover:bg-blue-50">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="min-w-0">
          <div className="font-black text-slate-950">{order.title}</div>
          <div className="mt-1 text-sm text-slate-500">{order.id} / {order.currentStage}</div>
          {order.deliveryDeadline && <div className="mt-2 text-xs font-bold text-slate-400">交付时间 {formatDate(order.deliveryDeadline)}</div>}
        </div>
        <div className="min-w-[120px] text-right">
          <div className="text-sm font-black text-slate-950">{order.progressPercent}%</div>
          <div className="mt-2 h-2 rounded-full bg-white">
            <div
              className="h-2 rounded-full bg-gradient-to-r from-blue-700 to-teal-500"
              style={{ width: `${Math.max(0, Math.min(100, order.progressPercent))}%` }}
            />
          </div>
          <div className="mt-2 text-xs text-slate-400">{order.status}</div>
        </div>
      </div>
    </Link>
  );
}

function formatMoney(value: number) {
  return `¥${Number(value || 0).toLocaleString('zh-CN')}`;
}

function formatDate(value: string) {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toLocaleDateString('zh-CN');
}

function Stat({ label, value }: { label: string; value: number }) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-4 text-center shadow-sm">
      <div className="text-2xl font-black text-slate-950">{value}</div>
      <div className="mt-1 text-xs font-bold text-slate-400">{label}</div>
    </div>
  );
}

function EmptyState({ text }: { text: string }) {
  return <div className="rounded-2xl border border-slate-200 bg-slate-50 p-5 text-sm leading-6 text-slate-500">{text}</div>;
}
