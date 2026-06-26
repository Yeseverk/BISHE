import { useEffect, useState } from 'react';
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
    <div className="py-10">
      <Container>
        <div className="grid gap-6 lg:grid-cols-[360px_1fr]">
          <GlassCard className="h-max p-6 lg:sticky lg:top-24">
            <span className="badge">Account</span>
            <h1 className="mt-4 text-3xl font-black text-white">用户中心</h1>
            <p className="mt-2 text-sm leading-6 text-white/52">
              使用提交需求时的手机号或邮箱登录，后端会通过 `X-Student-Token` 聚合你的需求、订单、付款和交付资料。
            </p>

            {!portal ? (
              <div className="mt-6 space-y-4">
                <label className="block">
                  <span className="mb-2 block text-sm font-bold text-white/66">手机号或邮箱</span>
                  <input className="field h-11 px-3" value={contact} onChange={(event) => setContact(event.target.value)} placeholder="13800138000 / name@example.com" />
                </label>
                <label className="block">
                  <span className="mb-2 block text-sm font-bold text-white/66">称呼</span>
                  <input className="field h-11 px-3" value={displayName} onChange={(event) => setDisplayName(event.target.value)} placeholder="例如 谢同学" />
                </label>
                <div>
                  <span className="mb-2 block text-sm font-bold text-white/66">验证码</span>
                  <div className="flex gap-2">
                    <input className="field h-11 min-w-0 px-3" value={code} onChange={(event) => setCode(event.target.value)} placeholder="6位验证码" />
                    <Button variant="secondary" className="min-w-[72px] shrink-0" onClick={sendCode} disabled={loading || codeCooldown > 0}>
                      {codeCooldown > 0 ? `${codeCooldown}s` : '发送'}
                    </Button>
                  </div>
                </div>
                {message && <div className="rounded-xl border border-[var(--success)]/30 bg-[var(--success)]/10 p-3 text-sm text-[var(--success)]">{message}</div>}
                {error && <div className="rounded-xl border border-[var(--danger)]/30 bg-[var(--danger)]/10 p-3 text-sm text-[var(--danger)]">{error}</div>}
                <Button block size="lg" onClick={login} disabled={loading}>
                  {loading ? '处理中...' : '验证码登录'}
                </Button>
              </div>
            ) : (
              <div className="mt-6">
                <div className="rounded-2xl border border-white/10 bg-white/[0.04] p-4">
                  <div className="text-sm text-white/42">当前账户</div>
                  <div className="mt-1 text-lg font-black text-white">{portal.account.displayName}</div>
                  <div className="mt-1 text-sm text-white/48">{portal.account.contact}</div>
                </div>
                <Button block className="mt-4" onClick={refreshPortal} disabled={loading}>
                  {loading ? '刷新中...' : '刷新数据'}
                </Button>
                <Button block variant="secondary" className="mt-4" onClick={logout}>退出登录</Button>
              </div>
            )}
          </GlassCard>

          <section className="space-y-6">
            {portal ? (
              <>
                <div className="grid gap-4 sm:grid-cols-5">
                  <Stat label="需求" value={portal.stats.leads} />
                  <Stat label="订单" value={portal.stats.orders} />
                  <Stat label="已支付" value={portal.stats.paidPayments} />
                  <Stat label="资料" value={portal.stats.files} />
                  <Stat label="售后" value={portal.stats.tickets} />
                </div>

                <GlassCard className="p-6">
                  <h2 className="text-xl font-black text-white">我的订单</h2>
                  <div className="mt-4 space-y-3">
                    {portal.orders.length === 0 ? (
                      <Empty text="暂无订单。提交需求后，顾问确认报价并创建订单，这里会自动出现。" />
                    ) : (
                      portal.orders.map((order) => (
                        <Link key={order.id} to="/orders" state={{ orderId: order.id }} className="block rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4 transition hover:bg-white/[0.06]">
                          <div className="flex flex-wrap items-center justify-between gap-3">
                            <div>
                              <div className="font-black text-white">{order.title}</div>
                              <div className="mt-1 text-sm text-white/42">{order.id} · {order.currentStage}</div>
                            </div>
                            <div className="text-right">
                              <div className="text-sm font-bold text-white">{order.progressPercent}%</div>
                              <div className="text-xs text-white/38">{order.status}</div>
                            </div>
                          </div>
                        </Link>
                      ))
                    )}
                  </div>
                </GlassCard>

                <GlassCard className="p-6">
                  <h2 className="text-xl font-black text-white">提醒</h2>
                  <div className="mt-4 grid gap-3 md:grid-cols-2">
                    {portal.notices.length === 0 ? (
                      <Empty text="暂无提醒" />
                    ) : (
                      portal.notices.map((notice) => (
                        <div key={`${notice.type}-${notice.title}`} className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4">
                          <div className="text-sm font-black text-white">{notice.title}</div>
                          <p className="mt-2 text-sm leading-6 text-white/48">{notice.content}</p>
                        </div>
                      ))
                    )}
                  </div>
                </GlassCard>

                <div className="grid gap-6 xl:grid-cols-3">
                  <GlassCard className="p-6">
                    <h2 className="text-xl font-black text-white">支付单</h2>
                    <div className="mt-4 space-y-3">
                      {portal.payments.length === 0 ? (
                        <Empty text="暂无支付单" />
                      ) : (
                        portal.payments.slice(0, 4).map((payment) => (
                          <div key={payment.id} className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4">
                            <div className="flex items-center justify-between gap-3">
                              <div className="min-w-0">
                                <div className="truncate text-sm font-black text-white">{payment.id}</div>
                                <div className="mt-1 text-xs text-white/42">{payment.channel} · {payment.paymentType}</div>
                              </div>
                              <div className="text-right">
                                <div className="text-sm font-black text-white">{formatMoney(payment.amount)}</div>
                                <div className="mt-1 text-xs text-white/40">{payment.status}</div>
                              </div>
                            </div>
                          </div>
                        ))
                      )}
                    </div>
                  </GlassCard>

                  <GlassCard className="p-6">
                    <h2 className="text-xl font-black text-white">交付资料</h2>
                    <div className="mt-4 space-y-3">
                      {portal.files.length === 0 ? (
                        <Empty text="暂无交付资料" />
                      ) : (
                        portal.files.slice(0, 4).map((file) => (
                          <div key={file.id} className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4">
                            <div className="font-black text-white">{file.fileName}</div>
                            <div className="mt-1 text-xs text-white/42">{file.stage} · {file.uploadedBy}</div>
                          </div>
                        ))
                      )}
                    </div>
                  </GlassCard>

                  <GlassCard className="p-6">
                    <h2 className="text-xl font-black text-white">售后工单</h2>
                    <div className="mt-4 space-y-3">
                      {portal.tickets.length === 0 ? (
                        <Empty text="暂无售后工单" />
                      ) : (
                        portal.tickets.slice(0, 4).map((ticket) => (
                          <div key={ticket.id} className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4">
                            <div className="font-black text-white">{ticket.title}</div>
                            <div className="mt-1 text-xs text-white/42">{ticket.category} · {ticket.status}</div>
                          </div>
                        ))
                      )}
                    </div>
                  </GlassCard>
                </div>

                <GlassCard className="p-6">
                  <h2 className="text-xl font-black text-white">需求记录</h2>
                  <div className="mt-4 space-y-3">
                    {portal.leads.length === 0 ? (
                      <Empty text="暂无需求记录" />
                    ) : (
                      portal.leads.map((lead) => (
                        <div key={lead.id} className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4">
                          <div className="font-black text-white">{lead.title}</div>
                          <div className="mt-1 text-sm text-white/42">{lead.id} · {lead.status}</div>
                        </div>
                      ))
                    )}
                  </div>
                </GlassCard>
              </>
            ) : (
              <GlassCard className="p-12 text-center">
                <h2 className="text-2xl font-black text-white">请先登录</h2>
                <p className="mx-auto mt-3 max-w-md text-sm leading-6 text-white/50">
                  登录后可以查看真实后端聚合的需求、订单、支付单、交付资料和售后工单。
                </p>
              </GlassCard>
            )}
          </section>
        </div>
      </Container>
    </div>
  );
}

function formatMoney(value: number) {
  return `¥${Number(value || 0).toLocaleString('zh-CN')}`;
}

function Stat({ label, value }: { label: string; value: number }) {
  return (
    <GlassCard className="p-4 text-center">
      <div className="text-2xl font-black text-white">{value}</div>
      <div className="mt-1 text-xs text-white/40">{label}</div>
    </GlassCard>
  );
}

function Empty({ text }: { text: string }) {
  return <div className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-5 text-sm text-white/42">{text}</div>;
}
