import { useEffect, useState, type ReactNode } from 'react';
import { Link } from 'react-router-dom';
import Container from '../components/ui/Container';
import GlassCard from '../components/ui/GlassCard';
import { Button } from '../components/ui/Button';
import {
  clearStudentSession,
  fetchPortal,
  getStudentToken,
  loginStudent,
  sendVerificationCode,
  type PortalData,
} from '../lib/services';
import { ApiError } from '../lib/api';
import { trackEvent } from '../lib/analytics';

export default function AccountPage() {
  const [contact, setContact] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [code, setCode] = useState('');
  const [portal, setPortal] = useState<PortalData | null>(null);
  const [loading, setLoading] = useState(false);
  const [codeCooldown, setCodeCooldown] = useState(0);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    if (!getStudentToken()) return;
    void refreshPortal();
  }, []);

  useEffect(() => {
    if (codeCooldown <= 0) return;
    const timer = window.setTimeout(() => setCodeCooldown((value) => Math.max(0, value - 1)), 1000);
    return () => window.clearTimeout(timer);
  }, [codeCooldown]);

  async function refreshPortal() {
    setLoading(true);
    setError('');
    try {
      const data = await fetchPortal();
      setPortal(data);
    } catch (err) {
      clearStudentSession();
      setPortal(null);
      setError(err instanceof Error ? err.message : '登录状态已失效，请重新登录');
    } finally {
      setLoading(false);
    }
  }

  async function sendCode() {
    if (!contact.trim()) {
      setError('请填写手机号或邮箱');
      return;
    }
    if (codeCooldown > 0) {
      return;
    }
    setLoading(true);
    setError('');
    setMessage('');
    try {
      await sendVerificationCode(contact.trim());
      setMessage('验证码已发送，请查看短信、邮箱或开发环境日志');
      setCodeCooldown(60);
    } catch (err) {
      setError(err instanceof Error ? err.message : '验证码发送失败');
    } finally {
      setLoading(false);
    }
  }

  async function login() {
    if (!contact.trim() || !code.trim()) {
      setError('请填写联系方式和验证码');
      return;
    }
    setLoading(true);
    setError('');
    try {
      const data = await loginStudent({
        contact: contact.trim(),
        displayName: displayName.trim() || '学生用户',
        verificationCode: code.trim(),
      });
      setPortal(data);
      trackEvent({ eventType: 'ACCOUNT_LOGIN', target: 'student_account', detail: data.account.id });
      setMessage('登录成功');
      window.dispatchEvent(new Event('storage'));
    } catch (err) {
      setError(err instanceof ApiError ? err.message : '登录失败，请检查验证码');
    } finally {
      setLoading(false);
    }
  }

  function logout() {
    clearStudentSession();
    setPortal(null);
    setMessage('');
    setError('');
    window.dispatchEvent(new Event('storage'));
  }

  return (
    <div className="py-10 sm:py-14">
      <Container>
        {portal ? (
          <AuthenticatedPortal
            portal={portal}
            loading={loading}
            onRefresh={refreshPortal}
            onLogout={logout}
          />
        ) : (
          <LoginPortal
            contact={contact}
            displayName={displayName}
            code={code}
            codeCooldown={codeCooldown}
            loading={loading}
            message={message}
            error={error}
            onContactChange={setContact}
            onDisplayNameChange={setDisplayName}
            onCodeChange={setCode}
            onSendCode={sendCode}
            onLogin={login}
          />
        )}
      </Container>
    </div>
  );
}

function LoginPortal({
  contact,
  displayName,
  code,
  codeCooldown,
  loading,
  message,
  error,
  onContactChange,
  onDisplayNameChange,
  onCodeChange,
  onSendCode,
  onLogin,
}: {
  contact: string;
  displayName: string;
  code: string;
  codeCooldown: number;
  loading: boolean;
  message: string;
  error: string;
  onContactChange: (value: string) => void;
  onDisplayNameChange: (value: string) => void;
  onCodeChange: (value: string) => void;
  onSendCode: () => void;
  onLogin: () => void;
}) {
  return (
    <section className="mx-auto max-w-[560px]">
      <div className="mb-6 text-center">
        <span className="eyebrow">Account Portal</span>
        <h1 className="mt-5 text-3xl font-black leading-tight text-slate-950 sm:text-4xl">登录用户中心</h1>
        <p className="mx-auto mt-3 max-w-md text-sm leading-7 text-slate-600">
          使用提交需求时的手机号或邮箱登录，查看订单进度、付款记录和交付资料。
        </p>
      </div>

      <GlassCard className="p-6 sm:p-7">
        <span className="badge">Secure Login</span>
        <h2 className="mt-4 text-2xl font-black text-slate-950">验证码登录</h2>

        <form
          className="mt-6 space-y-4"
          onSubmit={(event) => {
            event.preventDefault();
            void onLogin();
          }}
        >
          <Field
            label="手机号或邮箱"
            value={contact}
            onChange={onContactChange}
            placeholder="13800138000 / name@example.com"
            autoComplete="username"
          />
          <Field
            label="称呼"
            value={displayName}
            onChange={onDisplayNameChange}
            placeholder="例如 谢同学"
            autoComplete="name"
          />
          <div>
            <div className="mb-2 flex items-center justify-between gap-3">
              <span className="block text-sm font-black text-slate-700">验证码</span>
              <span className="text-xs font-bold text-slate-400">6 位数字，5 分钟内有效</span>
            </div>
            <div className="grid grid-cols-[minmax(0,1fr)_96px] gap-2">
              <input
                className="field h-12 px-3 text-base font-bold tracking-[0.24em]"
                value={code}
                onChange={(event) => onCodeChange(event.target.value)}
                placeholder="000000"
                inputMode="numeric"
                autoComplete="one-time-code"
              />
              <Button
                type="button"
                variant="secondary"
                className="h-12 px-3"
                onClick={onSendCode}
                disabled={loading || codeCooldown > 0}
              >
                {codeCooldown > 0 ? `${codeCooldown}s` : '发送'}
              </Button>
            </div>
          </div>

          {message && <Notice tone="success" text={message} />}
          {error && <Notice tone="danger" text={error} />}

          <Button type="submit" block size="lg" disabled={loading}>
            {loading ? '处理中...' : '进入用户中心'}
          </Button>
        </form>

        <div className="mt-5 rounded-2xl border border-blue-100 bg-blue-50 p-4">
          <div className="text-sm font-black text-blue-800">本地提示</div>
          <p className="mt-2 text-xs leading-5 text-slate-600">
            开发环境验证码会进入后端日志；生产环境需要配置真实短信或邮件发送器。
          </p>
        </div>
      </GlassCard>
    </section>
  );
}

function AuthenticatedPortal({
  portal,
  loading,
  onRefresh,
  onLogout,
}: {
  portal: PortalData;
  loading: boolean;
  onRefresh: () => void;
  onLogout: () => void;
}) {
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
            <div className="h-full rounded-[22px] border border-slate-200 bg-white p-5 shadow-sm">
              <div className="text-xs font-black uppercase text-slate-400">Latest Stage</div>
              {latestOrder ? (
                <>
                  <h2 className="mt-4 text-xl font-black leading-7 text-slate-950">{latestOrder.title}</h2>
                  <p className="mt-2 text-sm text-slate-500">{latestOrder.currentStage} / {latestOrder.status}</p>
                  <div className="mt-6 h-2 rounded-full bg-slate-100">
                    <div
                      className="h-2 rounded-full bg-gradient-to-r from-blue-700 to-teal-500"
                      style={{ width: `${Math.max(0, Math.min(100, latestOrder.progressPercent))}%` }}
                    />
                  </div>
                  <div className="mt-3 text-sm font-black text-slate-950">{latestOrder.progressPercent}%</div>
                </>
              ) : (
                <p className="mt-4 text-sm leading-6 text-slate-500">暂无订单。提交需求并由顾问确认后，这里会出现最新进度。</p>
              )}
            </div>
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
        <DataSection title="支付单" eyebrow="Payments">
          {portal.payments.length === 0 ? (
            <EmptyState text="暂无支付单" />
          ) : (
            portal.payments.slice(0, 4).map((payment) => (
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

        <DataSection title="交付资料" eyebrow="Files">
          {portal.files.length === 0 ? (
            <EmptyState text="暂无交付资料" />
          ) : (
            portal.files.slice(0, 4).map((file) => (
              <div key={file.id} className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
                <div className="font-black text-slate-950">{file.fileName}</div>
                <div className="mt-1 text-xs text-slate-500">{file.stage} / {file.uploadedBy}</div>
              </div>
            ))
          )}
        </DataSection>

        <DataSection title="售后工单" eyebrow="Tickets">
          {portal.tickets.length === 0 ? (
            <EmptyState text="暂无售后工单" />
          ) : (
            portal.tickets.slice(0, 4).map((ticket) => (
              <div key={ticket.id} className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
                <div className="font-black text-slate-950">{ticket.title}</div>
                <div className="mt-1 text-xs text-slate-500">{ticket.category} / {ticket.status}</div>
              </div>
            ))
          )}
        </DataSection>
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

function Field({
  label,
  value,
  onChange,
  placeholder,
  autoComplete,
}: {
  label: string;
  value: string;
  onChange: (value: string) => void;
  placeholder: string;
  autoComplete?: string;
}) {
  return (
    <label className="block">
      <span className="mb-2 block text-sm font-black text-slate-700">{label}</span>
      <input
        className="field h-12 px-3"
        value={value}
        onChange={(event) => onChange(event.target.value)}
        placeholder={placeholder}
        autoComplete={autoComplete}
      />
    </label>
  );
}

function Notice({ tone, text }: { tone: 'success' | 'danger'; text: string }) {
  const toneClass =
    tone === 'success'
      ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
      : 'border-rose-200 bg-rose-50 text-rose-700';
  return <div className={`rounded-xl border p-3 text-sm font-bold ${toneClass}`}>{text}</div>;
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
