import { Link, useNavigate, useParams } from 'react-router-dom';
import Container from '../components/ui/Container';
import GlassCard from '../components/ui/GlassCard';
import { Button } from '../components/ui/Button';
import ProjectCard, { ProjectCta } from '../components/market/ProjectCard';
import { findProject, formatPrice, PROJECTS } from '../lib/catalog';
import { addToCart } from '../lib/cart';

export default function CaseDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const project = findProject(id);

  if (!project) {
    return (
      <Container className="py-20 text-center">
        <div className="commerce-surface rounded-[24px] p-12">
          <h1 className="text-2xl font-black text-slate-950">项目不存在</h1>
          <Link to="/projects" className="mt-5 inline-flex">
            <Button>返回项目列表</Button>
          </Link>
        </div>
      </Container>
    );
  }

  const related = PROJECTS.filter((item) => item.id !== project.id).slice(0, 3);

  return (
    <div className="py-10">
      <Container>
        <div className="mb-5 flex flex-wrap items-center gap-2 text-sm text-slate-400">
          <Link to="/" className="hover:text-slate-950">首页</Link>
          <span>/</span>
          <Link to="/projects" className="hover:text-slate-950">项目</Link>
          <span>/</span>
          <span className="text-slate-700">{project.title}</span>
        </div>

        <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_410px]">
          <section className="space-y-6">
            <GlassCard className="overflow-hidden p-0">
              <div className="relative overflow-hidden bg-slate-50">
                <img src={project.cover} alt={project.title} className="aspect-[16/9] w-full object-cover" />
                <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-white via-white/[0.84] to-transparent p-6">
                  <span className="eyebrow">{project.category}</span>
                  <h1 className="mt-4 max-w-3xl text-3xl font-black leading-tight text-slate-950 sm:text-4xl">
                    {project.title}
                  </h1>
                  <p className="mt-3 max-w-2xl text-sm leading-7 text-slate-600">{project.description}</p>
                </div>
              </div>
              <div className="grid gap-3 p-4 sm:grid-cols-4">
                {[project.cover, ...PROJECTS.slice(0, 3).map((item) => item.cover)].map((src, index) => (
                  <div key={`${src}-${index}`} className="overflow-hidden rounded-2xl border border-slate-200 bg-slate-50">
                    <img src={src} alt="" className="aspect-video w-full object-cover" />
                  </div>
                ))}
              </div>
            </GlassCard>

            <GlassCard className="p-6">
              <div className="flex flex-wrap gap-6 border-b border-slate-200 pb-4 text-sm font-bold text-slate-400">
                <span className="text-slate-950">项目介绍</span>
                <span>技术栈</span>
                <span>功能模块</span>
                <span>交付内容</span>
              </div>
              <div className="mt-6">
                <p className="leading-8 text-slate-600">{project.longDescription}</p>

                <div className="mt-8 grid gap-4 md:grid-cols-3">
                  {project.highlights.map((highlight) => (
                    <div key={highlight} className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
                      <div className="text-sm font-black text-slate-950">{highlight}</div>
                    </div>
                  ))}
                </div>

                <h3 className="mt-8 text-lg font-black text-slate-950">主要功能模块</h3>
                <div className="mt-4 grid gap-3 sm:grid-cols-2">
                  {project.modules.map((module) => (
                    <div key={module} className="flex items-center gap-3 rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-slate-700 shadow-sm">
                      <span className="h-2 w-2 rounded-full" style={{ backgroundColor: project.accent }} />
                      {module}
                    </div>
                  ))}
                </div>
              </div>
            </GlassCard>

            <GlassCard className="p-6">
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <span className="eyebrow">Delivery Scope</span>
                  <h2 className="mt-4 text-2xl font-black text-slate-950">交付材料和答辩准备</h2>
                </div>
                <span className="badge">{project.duration}</span>
              </div>
              <div className="mt-5 grid gap-5 lg:grid-cols-[0.9fr_1.1fr]">
                <img
                  src="/images/hk-deliverables-package.png"
                  alt="源码、数据库和答辩材料交付包"
                  className="aspect-[16/10] w-full rounded-[22px] border border-slate-200 object-cover shadow-sm"
                />
                <div className="grid gap-3 md:grid-cols-2 lg:grid-cols-1">
                  {project.deliverables.map((item) => (
                    <div key={item} className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
                      <div className="font-black text-slate-950">{item}</div>
                      <p className="mt-2 text-sm leading-6 text-slate-500">随订单进度确认交付状态，避免资料和源码脱节。</p>
                    </div>
                  ))}
                </div>
              </div>
            </GlassCard>
          </section>

          <aside className="lg:sticky lg:top-24 lg:self-start">
            <GlassCard className="overflow-hidden p-0">
              <div className="border-b border-slate-200 bg-slate-50 p-6">
                <div className="flex flex-wrap gap-2">
                  {project.stack.map((tech) => (
                    <span key={tech} className="badge">{tech}</span>
                  ))}
                </div>
                <h2 className="mt-5 text-2xl font-black leading-8 text-slate-950">{project.title}</h2>
                <div className="mt-5 flex items-baseline gap-3">
                  <span className="text-4xl font-black text-slate-950">{formatPrice(project.price)}</span>
                  <span className="text-sm text-slate-300 line-through">{formatPrice(project.originalPrice)}</span>
                </div>
              </div>

              <div className="p-6">
                <div className="grid grid-cols-3 gap-3 text-center">
                  <Stat label="销量" value={String(project.sold)} />
                  <Stat label="浏览" value={`${(project.views / 1000).toFixed(1)}k`} />
                  <Stat label="评分" value={String(project.rating)} />
                </div>

                <div className="mt-6 space-y-3">
                  <ProjectCta project={project} />
                  <Button
                    block
                    variant="soft"
                    onClick={() => {
                      addToCart(project.id);
                      navigate('/cart');
                    }}
                  >
                    加微信沟通报价
                  </Button>
                </div>

                <div className="mt-6 rounded-2xl border border-emerald-200 bg-emerald-50 p-4">
                  <div className="text-sm font-black text-emerald-700">下单前先确认范围</div>
                  <p className="mt-2 text-xs leading-5 text-slate-600">
                    付款前由顾问确认功能、技术栈、交付时间和学校材料要求，前端不制造假支付成功。
                  </p>
                </div>

                <div className="mt-6 border-t border-slate-200 pt-5">
                  <div className="text-sm font-black text-slate-950">交付包含</div>
                  <div className="mt-3 space-y-2">
                    {project.deliverables.map((item) => (
                      <div key={item} className="flex items-center gap-2 text-sm text-slate-600">
                        <span className="h-1.5 w-1.5 rounded-full bg-[var(--success)]" />
                        {item}
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            </GlassCard>
          </aside>
        </div>

        <section className="mt-12">
          <div className="mb-5 flex flex-wrap items-end justify-between gap-4">
            <div>
              <span className="eyebrow">Related</span>
              <h2 className="mt-4 text-2xl font-black text-slate-950">相关推荐</h2>
            </div>
            <Link to="/projects">
              <Button variant="secondary">返回项目商城</Button>
            </Link>
          </div>
          <div className="grid gap-5 md:grid-cols-3">
            {related.map((item) => (
              <ProjectCard key={item.id} project={item} compact />
            ))}
          </div>
        </section>
      </Container>
    </div>
  );
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-3 shadow-sm">
      <div className="text-base font-black text-slate-950">{value}</div>
      <div className="mt-1 text-xs text-slate-400">{label}</div>
    </div>
  );
}
