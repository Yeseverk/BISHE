import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import Container from '../components/ui/Container';
import GlassCard from '../components/ui/GlassCard';
import { Button } from '../components/ui/Button';
import { cartProjects, clearCart, removeFromCart, updateCartQuantity } from '../lib/cart';
import { formatPrice } from '../lib/catalog';
import { productToLeadPayload, submitLead, type LeadResult } from '../lib/services';
import { trackEvent } from '../lib/analytics';

export default function CartPage() {
  const [version, setVersion] = useState(0);
  const [contact, setContact] = useState('');
  const [deadline, setDeadline] = useState('');
  const [budget, setBudget] = useState('');
  const [note, setNote] = useState('');
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState<LeadResult | null>(null);
  const [error, setError] = useState('');

  const entries = useMemo(() => cartProjects(), [version]);
  const total = entries.reduce((sum, entry) => sum + entry.project.price * entry.item.quantity, 0);

  const refresh = () => setVersion((value) => value + 1);

  async function submitIntent() {
    if (entries.length === 0) {
      setError('请先添加项目到意向单');
      return;
    }
    if (!contact.trim()) {
      setError('请填写手机号或邮箱，便于顾问联系');
      return;
    }

    setLoading(true);
    setError('');
    setResult(null);
    try {
      const primary = entries[0].project;
      const payload = productToLeadPayload(primary, {
        contact: contact.trim(),
        deadline: deadline.trim(),
        budgetIntent: budget.trim() || `${total}-${Math.max(total + 500, total * 2)}`,
        note: [
          note.trim(),
          `意向项目：${entries.map((entry) => `${entry.project.title} x${entry.item.quantity}`).join('；')}`,
        ].filter(Boolean).join('\n'),
      });
      const created = await submitLead(payload);
      trackEvent({ eventType: 'FORM_SUBMIT', target: 'cart_lead', detail: created.id });
      setResult(created);
      clearCart();
      refresh();
      window.setTimeout(() => window.scrollTo({ top: 0, behavior: 'smooth' }), 0);
    } catch (err) {
      setError(err instanceof Error ? err.message : '提交失败，请稍后重试');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="py-10">
      <Container>
        <div className="mb-6">
          <span className="badge">Intent Cart</span>
          <h1 className="mt-4 text-4xl font-black text-slate-950">意向单</h1>
          <p className="mt-2 text-sm text-slate-500">这里不是自动付款通道，而是给顾问确认需求、报价和排期的清单。</p>
        </div>

        {result && (
          <GlassCard className="mb-6 border-[var(--success)]/30 p-6">
            <div className="flex flex-wrap items-start justify-between gap-5">
              <div>
                <span className="badge">Lead Created</span>
                <div className="mt-3 text-2xl font-black text-slate-950">需求已提交：{result.id}</div>
                <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-600">
                  顾问会根据联系方式与你确认项目范围、交付内容和收款方式。后续可用同一联系方式登录用户中心查看需求与订单进度。
                </p>
              </div>
              <div className="flex flex-wrap gap-3">
                <Link to="/account">
                  <Button variant="secondary">打开用户中心</Button>
                </Link>
                <Link to="/projects">
                  <Button variant="soft">继续选项目</Button>
                </Link>
              </div>
            </div>
          </GlassCard>
        )}

        {!result && (
        <div className="grid gap-6 lg:grid-cols-[1fr_390px]">
          <section className="space-y-4">
            {entries.length === 0 ? (
              <GlassCard className="p-8 text-center sm:p-10">
                <div className="text-2xl font-black text-slate-950">意向单为空</div>
                <p className="mx-auto mt-2 max-w-md text-sm leading-6 text-slate-500">
                  先选一个现成项目，或直接提交学校要求做定制评估。
                </p>
                <div className="mt-6 flex flex-wrap justify-center gap-3">
                  <Link to="/projects">
                    <Button>浏览项目</Button>
                  </Link>
                  <Link to="/custom">
                    <Button variant="secondary">提交定制需求</Button>
                  </Link>
                </div>
              </GlassCard>
            ) : (
              entries.map(({ item, project }) => (
                <GlassCard key={project.id} className="p-5">
                  <div className="flex gap-4">
                    <img src={project.cover} alt={project.title} className="h-24 w-36 rounded-2xl object-cover" />
                    <div className="min-w-0 flex-1">
                      <h3 className="font-black text-slate-950">{project.title}</h3>
                      <p className="mt-1 text-sm text-slate-500">{project.description}</p>
                      <div className="mt-3 flex flex-wrap gap-2">
                        {project.stack.slice(0, 3).map((stack) => (
                          <span key={stack} className="badge">{stack}</span>
                        ))}
                      </div>
                    </div>
                    <div className="flex min-w-[150px] flex-col items-end justify-between">
                      <div className="text-xl font-black text-slate-950">{formatPrice(project.price)}</div>
                      <div className="flex items-center gap-2 rounded-xl border border-slate-200 bg-slate-50 p-1">
                        <button className="h-8 w-8 rounded-lg text-slate-600 hover:bg-white" onClick={() => { updateCartQuantity(project.id, item.quantity - 1); refresh(); }}>
                          -
                        </button>
                        <span className="w-8 text-center text-sm font-bold text-slate-950">{item.quantity}</span>
                        <button className="h-8 w-8 rounded-lg text-slate-600 hover:bg-white" onClick={() => { updateCartQuantity(project.id, item.quantity + 1); refresh(); }}>
                          +
                        </button>
                      </div>
                      <button className="text-sm text-slate-400 hover:text-[var(--danger)]" onClick={() => { removeFromCart(project.id); refresh(); }}>
                        删除
                      </button>
                    </div>
                  </div>
                </GlassCard>
              ))
            )}
          </section>

          <aside className="lg:sticky lg:top-24 lg:self-start">
            <GlassCard className="p-6">
              <h2 className="text-xl font-black text-slate-950">提交给顾问</h2>
              <div className="mt-5 space-y-4">
                <label className="block">
                  <span className="mb-2 block text-sm font-bold text-slate-700">手机号或邮箱</span>
                  <input className="field h-11 px-3" value={contact} onChange={(event) => setContact(event.target.value)} placeholder="用于验证码登录和顾问联系" />
                </label>
                <label className="block">
                  <span className="mb-2 block text-sm font-bold text-slate-700">期望截止时间</span>
                  <input className="field h-11 px-3" value={deadline} onChange={(event) => setDeadline(event.target.value)} placeholder="例如 7 天内 / 6月30日前" />
                </label>
                <label className="block">
                  <span className="mb-2 block text-sm font-bold text-slate-700">预算意向</span>
                  <input className="field h-11 px-3" value={budget} onChange={(event) => setBudget(event.target.value)} placeholder="例如 500-1000" />
                </label>
                <label className="block">
                  <span className="mb-2 block text-sm font-bold text-slate-700">学校要求或补充说明</span>
                  <textarea className="field min-h-[110px] px-3 py-3" value={note} onChange={(event) => setNote(event.target.value)} placeholder="技术栈、功能模块、论文/答辩材料要求" />
                </label>
              </div>

              <div className="mt-6 border-t border-slate-200 pt-5">
                <div className="flex items-center justify-between text-sm text-slate-500">
                  <span>参考合计</span>
                  <span className="text-2xl font-black text-slate-950">{formatPrice(total)}</span>
                </div>
                <p className="mt-2 text-xs leading-5 text-slate-400">最终价格以人工确认的项目范围、周期和学校要求为准。</p>
              </div>

              <div className="mt-5 rounded-2xl border border-slate-200 bg-slate-50 p-4">
                <div className="text-sm font-black text-slate-950">提交后流程</div>
                <div className="mt-3 space-y-2 text-xs leading-5 text-slate-500">
                  <div>1. 后端创建真实需求编号</div>
                  <div>2. 顾问确认范围、报价和排期</div>
                  <div>3. 登录用户中心查看订单推进</div>
                </div>
              </div>

              {error && <div className="mt-4 rounded-xl border border-[var(--danger)]/30 bg-[var(--danger)]/10 p-3 text-sm text-[var(--danger)]">{error}</div>}

              <Button block size="lg" className="mt-5" disabled={loading || entries.length === 0} onClick={submitIntent}>
                {loading ? '提交中...' : '提交需求，添加顾问微信'}
              </Button>
            </GlassCard>
          </aside>
        </div>
        )}
      </Container>
    </div>
  );
}
