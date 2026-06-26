import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import Container from '../components/ui/Container';
import GlassCard from '../components/ui/GlassCard';
import { Button } from '../components/ui/Button';
import {
  createTicket,
  fetchOrder,
  fetchOrderFiles,
  fetchOrderTickets,
  getStudentToken,
  type AfterSalesTicket,
  type DeliverableFile,
  type ServiceOrder,
} from '../lib/services';
import { trackEvent } from '../lib/analytics';

export default function OrderPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const initialOrderId = (location.state as { orderId?: string } | null)?.orderId || '';
  const [orderNo, setOrderNo] = useState(initialOrderId);
  const [order, setOrder] = useState<ServiceOrder | null>(null);
  const [files, setFiles] = useState<DeliverableFile[]>([]);
  const [tickets, setTickets] = useState<AfterSalesTicket[]>([]);
  const [ticketTitle, setTicketTitle] = useState('');
  const [ticketContent, setTicketContent] = useState('');
  const [ticketCategory, setTicketCategory] = useState('运行问题');
  const [ticketMessage, setTicketMessage] = useState('');
  const [submittingTicket, setSubmittingTicket] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const token = getStudentToken();

  useEffect(() => {
    if (initialOrderId && token) {
      void query(initialOrderId);
    }
  }, []);

  async function query(value = orderNo) {
    if (!token) {
      setError('请先登录学生账户，再查询订单');
      return;
    }
    const clean = value.trim();
    if (!clean) {
      setError('请输入订单编号或需求编号');
      return;
    }
    setLoading(true);
    setError('');
    setOrder(null);
    setFiles([]);
    setTickets([]);
    setTicketMessage('');
    try {
      const data = await fetchOrder(clean, token);
      trackEvent({ eventType: 'ORDER_QUERY', target: 'order_lookup', detail: data.id });
      setOrder(data);
      try {
        const orderFiles = await fetchOrderFiles(data.id);
        setFiles(orderFiles);
      } catch {
        setFiles([]);
      }
      try {
        const orderTickets = await fetchOrderTickets(data.id);
        setTickets(orderTickets);
      } catch {
        setTickets([]);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : '订单查询失败');
    } finally {
      setLoading(false);
    }
  }

  async function submitTicket() {
    if (!order) {
      return;
    }
    if (!ticketTitle.trim() || !ticketContent.trim()) {
      setTicketMessage('请填写问题标题和详细说明');
      return;
    }
    setSubmittingTicket(true);
    setTicketMessage('');
    try {
      const created = await createTicket(order.id, {
        category: ticketCategory,
        title: ticketTitle.trim(),
        content: ticketContent.trim(),
        priority: 'NORMAL',
      });
      setTickets((current) => [created, ...current]);
      setTicketTitle('');
      setTicketContent('');
      setTicketMessage('售后请求已提交，顾问会按订单上下文跟进');
      trackEvent({ eventType: 'FORM_SUBMIT', target: 'after_sales_ticket', detail: created.id });
    } catch (err) {
      setTicketMessage(err instanceof Error ? err.message : '售后请求提交失败');
    } finally {
      setSubmittingTicket(false);
    }
  }

  return (
    <div className="py-10">
      <Container>
        <div className="grid gap-6 lg:grid-cols-[390px_1fr]">
          <GlassCard className="h-max p-6 lg:sticky lg:top-24">
            <span className="badge">Order Tracking</span>
            <h1 className="mt-4 text-3xl font-black text-white">订单进度</h1>
            <p className="mt-2 text-sm leading-6 text-white/52">
              订单查询必须使用登录后的 `X-Student-Token`，后端会校验订单归属，避免订单信息泄露。
            </p>
            <div className="mt-6 space-y-3">
              <input
                className="field h-12 px-4"
                value={orderNo}
                onChange={(event) => setOrderNo(event.target.value)}
                onKeyDown={(event) => event.key === 'Enter' && query()}
                placeholder="ORDER / LEAD 编号"
              />
              <Button block size="lg" onClick={() => query()} disabled={loading}>
                {loading ? '查询中...' : '查询订单'}
              </Button>
              {!token && (
                <Link to="/account" className="block">
                  <Button block variant="secondary">去登录</Button>
                </Link>
              )}
            </div>
            {error && <div className="mt-4 rounded-xl border border-[var(--danger)]/30 bg-[var(--danger)]/10 p-3 text-sm text-[var(--danger)]">{error}</div>}
          </GlassCard>

          <section>
            {order ? (
              <div className="space-y-6">
                <GlassCard className="p-6">
                  <div className="flex flex-wrap items-start justify-between gap-4">
                    <div>
                      <div className="text-sm text-white/38">{order.id}</div>
                      <h2 className="mt-2 text-2xl font-black text-white">{order.title}</h2>
                      <div className="mt-2 text-sm text-white/46">{order.currentStage} · {order.status}</div>
                    </div>
                    <Link to="/payment" state={{ order }}>
                      <Button disabled={order.unpaidAmount <= 0}>创建支付单</Button>
                    </Link>
                  </div>

                  <div className="mt-6">
                    <div className="mb-2 flex items-center justify-between text-sm">
                      <span className="text-white/50">项目进度</span>
                      <span className="font-black text-white">{order.progressPercent}%</span>
                    </div>
                    <div className="h-3 rounded-full bg-white/[0.06]">
                      <div className="h-3 rounded-full bg-white" style={{ width: `${Math.min(100, Math.max(0, order.progressPercent))}%` }} />
                    </div>
                  </div>

                  <div className="mt-6 grid gap-3 sm:grid-cols-3">
                    <Money label="项目总额" value={order.totalAmount} />
                    <Money label="已支付" value={order.paidAmount} />
                    <Money label="待支付" value={order.unpaidAmount} />
                  </div>
                </GlassCard>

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

                <GlassCard className="p-6">
                  <h3 className="text-xl font-black text-white">交付资料</h3>
                  <div className="mt-4 space-y-3">
                    {files.length === 0 ? (
                      <div className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-5 text-sm text-white/42">暂无交付资料</div>
                    ) : (
                      files.map((file) => (
                        <div key={file.id} className="flex items-center justify-between rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4">
                          <div>
                            <div className="font-bold text-white">{file.fileName}</div>
                            <div className="mt-1 text-sm text-white/42">{file.stage} · {file.uploadedBy}</div>
                          </div>
                          <span className="badge">{file.fileType}</span>
                        </div>
                      ))
                    )}
                  </div>
                </GlassCard>

                <GlassCard className="p-6">
                  <div className="flex flex-wrap items-start justify-between gap-4">
                    <div>
                      <h3 className="text-xl font-black text-white">售后支持</h3>
                      <p className="mt-2 text-sm leading-6 text-white/50">
                        运行环境、演示流程、学校补充要求或交付资料问题，都可以在这里提交给顾问。
                      </p>
                    </div>
                    <span className="badge">{tickets.length} Tickets</span>
                  </div>

                  <div className="mt-5 grid gap-5 xl:grid-cols-[1fr_360px]">
                    <div className="space-y-3">
                      {tickets.length === 0 ? (
                        <div className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-5 text-sm text-white/42">
                          暂无售后工单
                        </div>
                      ) : (
                        tickets.map((ticket) => (
                          <div key={ticket.id} className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4">
                            <div className="flex flex-wrap items-center justify-between gap-3">
                              <div>
                                <div className="font-black text-white">{ticket.title}</div>
                                <div className="mt-1 text-sm text-white/42">{ticket.category} · {ticket.priority}</div>
                              </div>
                              <span className="badge">{ticket.status}</span>
                            </div>
                            {ticket.resolution && (
                              <p className="mt-3 rounded-xl bg-white/[0.04] p-3 text-sm leading-6 text-white/55">
                                {ticket.resolution}
                              </p>
                            )}
                          </div>
                        ))
                      )}
                    </div>

                    <div className="rounded-[20px] border border-white/[0.08] bg-white/[0.035] p-4">
                      <div className="text-sm font-black text-white">提交售后请求</div>
                      <div className="mt-4 space-y-3">
                        <select
                          className="field h-11 px-3"
                          value={ticketCategory}
                          onChange={(event) => setTicketCategory(event.target.value)}
                        >
                          <option value="运行问题">运行问题</option>
                          <option value="演示答辩">演示答辩</option>
                          <option value="资料补充">资料补充</option>
                          <option value="需求变更">需求变更</option>
                        </select>
                        <input
                          className="field h-11 px-3"
                          value={ticketTitle}
                          onChange={(event) => setTicketTitle(event.target.value)}
                          placeholder="例如：本地启动报错"
                        />
                        <textarea
                          className="field min-h-[110px] px-3 py-3"
                          value={ticketContent}
                          onChange={(event) => setTicketContent(event.target.value)}
                          placeholder="描述你的环境、报错、学校新要求或需要补充的资料"
                        />
                      </div>
                      {ticketMessage && (
                        <div className="mt-3 rounded-xl border border-white/[0.08] bg-black/20 p-3 text-sm text-white/58">
                          {ticketMessage}
                        </div>
                      )}
                      <Button block className="mt-4" disabled={submittingTicket} onClick={submitTicket}>
                        {submittingTicket ? '提交中...' : '提交售后请求'}
                      </Button>
                    </div>
                  </div>
                </GlassCard>
              </div>
            ) : (
              <GlassCard className="p-12 text-center">
                <h2 className="text-2xl font-black text-white">输入订单编号查看进度</h2>
                <p className="mx-auto mt-3 max-w-md text-sm leading-6 text-white/50">
                  如果还没有订单，请先提交需求或在用户中心查看已关联订单。
                </p>
                <Button className="mt-6" variant="secondary" onClick={() => navigate('/account')}>打开用户中心</Button>
              </GlassCard>
            )}
          </section>
        </div>
      </Container>
    </div>
  );
}

function Money({ label, value }: { label: string; value: number }) {
  return (
    <div className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4">
      <div className="text-xs text-white/40">{label}</div>
      <div className="mt-1 text-xl font-black text-white">¥{Number(value || 0).toLocaleString('zh-CN')}</div>
    </div>
  );
}
