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
        <div className="market-panel rounded-[24px] p-12">
          <h1 className="text-2xl font-black text-white">项目不存在</h1>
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
        <div className="mb-5 flex items-center gap-2 text-sm text-white/40">
          <Link to="/" className="hover:text-white">首页</Link>
          <span>/</span>
          <Link to="/projects" className="hover:text-white">项目</Link>
          <span>/</span>
          <span className="text-white/70">{project.title}</span>
        </div>

        <div className="grid gap-6 lg:grid-cols-[1fr_390px]">
          <section className="space-y-6">
            <GlassCard className="overflow-hidden p-4">
              <div className="overflow-hidden rounded-[22px] border border-white/10 bg-[#0b111b]">
                <img src={project.cover} alt={project.title} className="aspect-[16/9] w-full object-cover" />
              </div>
              <div className="mt-4 grid grid-cols-4 gap-3">
                {[project.cover, ...PROJECTS.slice(0, 3).map((item) => item.cover)].map((src, index) => (
                  <div key={`${src}-${index}`} className="overflow-hidden rounded-xl border border-white/10 bg-white/[0.04]">
                    <img src={src} alt="" className="aspect-video w-full object-cover opacity-80" />
                  </div>
                ))}
              </div>
            </GlassCard>

            <GlassCard className="p-6">
              <div className="flex flex-wrap gap-6 border-b border-white/[0.08] pb-4 text-sm font-bold text-white/50">
                <span className="text-white">项目介绍</span>
                <span>技术栈</span>
                <span>功能模块</span>
                <span>交付内容</span>
              </div>
              <div className="mt-6">
                <h2 className="text-2xl font-black text-white">{project.title}</h2>
                <p className="mt-4 leading-8 text-white/58">{project.longDescription}</p>

                <div className="mt-8 grid gap-4 md:grid-cols-2">
                  {project.highlights.map((highlight) => (
                    <div key={highlight} className="rounded-2xl border border-white/[0.08] bg-white/[0.04] p-4">
                      <div className="text-sm font-bold text-white">{highlight}</div>
                    </div>
                  ))}
                </div>

                <h3 className="mt-8 text-lg font-black text-white">主要功能</h3>
                <div className="mt-4 grid gap-3 sm:grid-cols-2">
                  {project.modules.map((module) => (
                    <div key={module} className="flex items-center gap-3 rounded-2xl border border-white/[0.08] bg-white/[0.035] px-4 py-3 text-sm text-white/72">
                      <span className="h-2 w-2 rounded-full" style={{ backgroundColor: project.accent }} />
                      {module}
                    </div>
                  ))}
                </div>
              </div>
            </GlassCard>
          </section>

          <aside className="lg:sticky lg:top-24 lg:self-start">
            <GlassCard className="p-6">
              <div className="flex flex-wrap gap-2">
                {project.stack.map((tech) => (
                  <span key={tech} className="badge">{tech}</span>
                ))}
              </div>
              <h1 className="mt-5 text-2xl font-black leading-8 text-white">{project.title}</h1>
              <div className="mt-5 flex items-baseline gap-3">
                <span className="text-3xl font-black text-white">{formatPrice(project.price)}</span>
                <span className="text-sm text-white/32 line-through">{formatPrice(project.originalPrice)}</span>
              </div>
              <div className="mt-5 grid grid-cols-3 gap-3 text-center">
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

              <div className="mt-6 border-t border-white/[0.08] pt-5">
                <div className="text-sm font-black text-white">交付包含</div>
                <div className="mt-3 space-y-2">
                  {project.deliverables.map((item) => (
                    <div key={item} className="flex items-center gap-2 text-sm text-white/56">
                      <span className="h-1.5 w-1.5 rounded-full bg-[var(--success)]" />
                      {item}
                    </div>
                  ))}
                </div>
              </div>
            </GlassCard>
          </aside>
        </div>

        <section className="mt-12">
          <h2 className="mb-5 text-2xl font-black text-white">相关推荐</h2>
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
    <div className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-3">
      <div className="text-base font-black text-white">{value}</div>
      <div className="mt-1 text-xs text-white/40">{label}</div>
    </div>
  );
}
