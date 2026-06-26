import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import Container from '../components/ui/Container';
import GlassCard from '../components/ui/GlassCard';
import { Button } from '../components/ui/Button';
import ProjectCard from '../components/market/ProjectCard';
import { HOME_STATS, SERVICE_POINTS } from '../lib/brand';
import { PROJECTS } from '../lib/catalog';
import {
  fetchSchoolRequirements,
  fetchServicePackages,
  type SchoolRequirement,
  type ServicePackage,
} from '../lib/services';

const fallbackPackages: ServicePackage[] = [
  {
    id: 'LOCAL-STANDARD',
    name: '标准答辩版',
    badge: '主推',
    targetUser: '大多数毕设/课设用户',
    description: '覆盖项目方案、源码结构、数据库设计、部署运行说明和答辩演示梳理。',
    anchorPrice: 2600,
    depositRate: 0.35,
    includedItems: ['项目方案', '源码结构说明', '数据库设计', '部署运行说明'],
    boundaries: ['先确认范围再报价', '新增模块需重新评估'],
    visualLevel: '专业',
    deliveryCycle: '20-35 天',
    sortOrder: 20,
    status: 'ACTIVE',
  },
];

const fallbackRequirements: SchoolRequirement[] = [
  {
    id: 'LOCAL-VUE',
    scenario: '允许前后端分离展示',
    matchKeyword: 'Vue',
    recommendedStack: 'Spring Boot + Vue3 + MySQL',
    recommendedPackage: '增强展示版',
    requiredMaterials: ['接口说明', '数据库设计', '部署说明'],
    riskWarnings: ['先确认学校是否允许前后端分离'],
    replyScript: '如果学校允许 Vue，建议优先做展示效果更强的版本。',
    sortOrder: 10,
    status: 'ACTIVE',
  },
];

export default function HomePage() {
  const featured = PROJECTS.slice(0, 3);
  const [packages, setPackages] = useState<ServicePackage[]>(fallbackPackages);
  const [requirements, setRequirements] = useState<SchoolRequirement[]>(fallbackRequirements);
  const [catalogSource, setCatalogSource] = useState<'backend' | 'fallback'>('fallback');

  useEffect(() => {
    let alive = true;
    Promise.all([fetchServicePackages(), fetchSchoolRequirements()])
      .then(([nextPackages, nextRequirements]) => {
        if (!alive) return;
        setPackages(nextPackages.length > 0 ? nextPackages : fallbackPackages);
        setRequirements(nextRequirements.length > 0 ? nextRequirements : fallbackRequirements);
        setCatalogSource('backend');
      })
      .catch(() => {
        if (!alive) return;
        setPackages(fallbackPackages);
        setRequirements(fallbackRequirements);
        setCatalogSource('fallback');
      });
    return () => {
      alive = false;
    };
  }, []);

  return (
    <div>
      <Hero />
      <Container className="mt-8">
        <div className="grid gap-4 sm:grid-cols-4">
          {HOME_STATS.map((stat) => (
            <GlassCard key={stat.label} className="p-5">
              <div className="text-2xl font-black text-white">{stat.value}</div>
              <div className="mt-1 text-sm text-white/46">{stat.label}</div>
            </GlassCard>
          ))}
        </div>
      </Container>

      <Container className="mt-16">
        <div className="mb-6 flex items-end justify-between gap-6">
          <div>
            <span className="badge">Featured Projects</span>
            <h2 className="mt-4 text-3xl font-black tracking-tight text-white">热门项目源码</h2>
          </div>
          <Link to="/projects">
            <Button variant="secondary">查看全部项目</Button>
          </Link>
        </div>
        <div className="grid gap-5 md:grid-cols-3">
          {featured.map((project) => (
            <ProjectCard key={project.id} project={project} />
          ))}
        </div>
      </Container>

      <Container className="mt-16">
        <div className="grid gap-5 md:grid-cols-4">
          {SERVICE_POINTS.map((point, index) => (
            <GlassCard key={point.title} className="p-6">
              <div className="flex h-11 w-11 items-center justify-center rounded-2xl border border-white/10 bg-white/[0.05] text-sm font-black text-white">
                0{index + 1}
              </div>
              <h3 className="mt-5 text-lg font-bold text-white">{point.title}</h3>
              <p className="mt-2 text-sm leading-6 text-white/50">{point.desc}</p>
            </GlassCard>
          ))}
        </div>
      </Container>

      <Container className="mt-16">
        <ConversionBoard />
      </Container>

      <Container className="mt-16">
        <PackageBoard packages={packages} requirements={requirements} source={catalogSource} />
      </Container>

      <Container className="mt-16">
        <GlassCard className="grid overflow-hidden lg:grid-cols-[0.9fr_1.1fr]">
          <div className="p-8 lg:p-10">
            <span className="badge">About HangKai</span>
            <h2 className="mt-5 text-3xl font-black tracking-tight text-white">先沟通，再成交，低成本完成商业闭环</h2>
            <p className="mt-4 max-w-xl text-sm leading-7 text-white/56">
              当前阶段以项目顾问微信沟通和人工确认收款为主，不接入非正式收款方案。用户提交需求后进入意向单，运营确认范围、报价和排期，再在后台推进订单。
            </p>
            <div className="mt-7 flex flex-wrap gap-3">
              <Link to="/custom">
                <Button>提交定制需求</Button>
              </Link>
              <Link to="/account">
                <Button variant="secondary">查看我的订单</Button>
              </Link>
            </div>
          </div>
          <div className="relative min-h-[320px] border-t border-white/[0.06] bg-[#0e1522] p-6 lg:border-l lg:border-t-0">
            <DashboardPreview />
          </div>
        </GlassCard>
      </Container>
    </div>
  );
}

function Hero() {
  return (
    <section className="relative overflow-hidden">
      <Container className="grid min-h-[620px] items-center gap-12 py-16 lg:grid-cols-[0.9fr_1.1fr]">
        <div>
          <span className="badge">HangKai Code Market</span>
          <h1 className="mt-6 max-w-xl text-5xl font-black leading-[1.08] tracking-tight text-white lg:text-6xl">
            优质项目源码，助力你的课设与毕设
          </h1>
          <p className="mt-6 max-w-lg text-base leading-8 text-white/58">
            覆盖 Java、Spring Boot、Vue、Python、Android 等常见学校要求。项目可运行、可演示、可讲解，也支持按学校要求定制开发。
          </p>
          <div className="mt-8 flex flex-wrap gap-3">
            <Link to="/projects">
              <Button size="lg">浏览项目</Button>
            </Link>
            <Link to="/custom">
              <Button size="lg" variant="secondary">发布需求</Button>
            </Link>
          </div>
          <div className="mt-8 grid max-w-xl gap-3 sm:grid-cols-3">
            {[
              ['真实线索', '需求进入后端编号'],
              ['订单推进', '阶段、资料、售后可查'],
              ['人工收款', '不伪造支付成功'],
            ].map(([title, desc]) => (
              <div key={title} className="rounded-2xl border border-white/[0.08] bg-white/[0.045] p-4">
                <div className="text-sm font-black text-white">{title}</div>
                <div className="mt-1 text-xs leading-5 text-white/44">{desc}</div>
              </div>
            ))}
          </div>
        </div>
        <HeroDevice />
      </Container>
    </section>
  );
}

function HeroDevice() {
  return (
    <div className="relative">
      <div className="market-panel rounded-[30px] p-4">
        <div className="rounded-[24px] border border-white/10 bg-[#05080d] p-4 shadow-2xl">
          <div className="mb-4 flex items-center justify-between">
            <div className="flex gap-1.5">
              <span className="h-2.5 w-2.5 rounded-full bg-[#ff5f57]" />
              <span className="h-2.5 w-2.5 rounded-full bg-[#febc2e]" />
              <span className="h-2.5 w-2.5 rounded-full bg-[#28c840]" />
            </div>
            <div className="text-xs font-semibold text-white/38">hangkai.market</div>
          </div>
          <div className="mb-4 grid gap-3 md:grid-cols-3">
            {[
              ['需求评估', '12 min'],
              ['可运行项目', '99%'],
              ['交付资料', '5 类'],
            ].map(([label, value]) => (
              <div key={label} className="rounded-2xl border border-white/10 bg-white/[0.045] p-3">
                <div className="text-lg font-black text-white">{value}</div>
                <div className="mt-1 text-xs text-white/42">{label}</div>
              </div>
            ))}
          </div>
          <div className="grid gap-4 md:grid-cols-[0.72fr_1fr]">
            <div className="space-y-3">
              <div className="h-8 rounded-xl bg-white/[0.08]" />
              <div className="h-24 rounded-2xl border border-white/10 bg-white/[0.05]" />
              <div className="grid grid-cols-2 gap-3">
                <div className="h-20 rounded-2xl bg-white/[0.05]" />
                <div className="h-20 rounded-2xl bg-white/[0.05]" />
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              {PROJECTS.slice(0, 4).map((project) => (
                <div key={project.id} className="rounded-2xl border border-white/10 bg-white/[0.04] p-2">
                  <img src={project.cover} alt="" className="aspect-[16/10] rounded-xl object-cover" />
                  <div className="mt-2 h-3 rounded-full bg-white/[0.12]" />
                  <div className="mt-2 h-3 w-1/2 rounded-full bg-white/[0.08]" />
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

function ConversionBoard() {
  const steps = [
    { label: '选择项目', desc: '先用项目库锁定题材、技术路线和预算区间。' },
    { label: '提交意向', desc: '留下联系方式、学校要求、交付时间和补充说明。' },
    { label: '顾问确认', desc: '人工确认范围、报价、排期和付款备注，避免误会。' },
    { label: '后台推进', desc: '订单、支付、资料和售后都回到后端状态流转。' },
  ];

  return (
    <GlassCard className="overflow-hidden p-0">
      <div className="grid lg:grid-cols-[0.9fr_1.1fr]">
        <div className="border-b border-white/[0.08] p-8 lg:border-b-0 lg:border-r lg:p-10">
          <span className="badge">Commercial Flow</span>
          <h2 className="mt-5 text-3xl font-black tracking-tight text-white">从项目意向到交付确认，全链路闭环</h2>
          <p className="mt-4 text-sm leading-7 text-white/56">
            前台负责转化和信息收集，后台负责订单、支付、文件和售后状态。当前付款以顾问沟通和人工确认为主，后续商户资质下来后可平滑替换为微信 / 支付宝正式收单。
          </p>
          <div className="mt-7 grid grid-cols-3 gap-3">
            <Metric value="0" label="前台假成功" />
            <Metric value="4" label="核心转化节点" />
            <Metric value="1" label="后端真实状态源" />
          </div>
        </div>
        <div className="grid gap-3 p-6 sm:grid-cols-2 lg:p-8">
          {steps.map((step, index) => (
            <div key={step.label} className="rounded-[20px] border border-white/[0.08] bg-white/[0.035] p-5">
              <div className="flex items-center justify-between">
                <span className="text-xs font-black uppercase tracking-[0.22em] text-white/34">Step {index + 1}</span>
                <span className="flex h-8 w-8 items-center justify-center rounded-full bg-white text-xs font-black text-black">
                  {index + 1}
                </span>
              </div>
              <h3 className="mt-5 text-lg font-black text-white">{step.label}</h3>
              <p className="mt-2 text-sm leading-6 text-white/50">{step.desc}</p>
            </div>
          ))}
        </div>
      </div>
    </GlassCard>
  );
}

function Metric({ value, label }: { value: string; label: string }) {
  return (
    <div className="rounded-2xl border border-white/[0.08] bg-black/20 p-4">
      <div className="text-2xl font-black text-white">{value}</div>
      <div className="mt-1 text-xs text-white/42">{label}</div>
    </div>
  );
}

function PackageBoard({
  packages,
  requirements,
  source,
}: {
  packages: ServicePackage[];
  requirements: SchoolRequirement[];
  source: 'backend' | 'fallback';
}) {
  return (
    <GlassCard className="overflow-hidden p-0">
      <div className="border-b border-white/[0.08] p-8 lg:p-10">
        <div className="flex flex-wrap items-end justify-between gap-4">
          <div>
            <span className="badge">Service Matrix</span>
            <h2 className="mt-5 text-3xl font-black tracking-tight text-white">按学校要求和预算匹配服务方案</h2>
            <p className="mt-3 max-w-2xl text-sm leading-7 text-white/54">
              套餐、边界和学校要求来自后端公开配置。前台只负责呈现和转化，最终报价仍由顾问结合真实需求确认。
            </p>
          </div>
          <span className="badge">{source === 'backend' ? 'Backend Live' : 'Local Fallback'}</span>
        </div>
      </div>

      <div className="grid gap-5 p-6 lg:grid-cols-[1.1fr_0.9fr] lg:p-8">
        <div className="grid gap-4 md:grid-cols-2">
          {packages.slice(0, 4).map((item) => (
            <div key={item.id} className="rounded-[22px] border border-white/[0.08] bg-white/[0.035] p-5">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <span className="badge">{item.badge || '方案'}</span>
                  <h3 className="mt-4 text-xl font-black text-white">{item.name}</h3>
                  <p className="mt-2 text-sm text-white/44">{item.targetUser}</p>
                </div>
                <div className="text-right">
                  <div className="text-2xl font-black text-white">¥{Number(item.anchorPrice || 0).toLocaleString('zh-CN')}</div>
                  <div className="mt-1 text-xs text-white/38">订金 {Math.round(Number(item.depositRate || 0) * 100)}%</div>
                </div>
              </div>
              <p className="mt-4 min-h-[48px] text-sm leading-6 text-white/52">{item.description}</p>
              <div className="mt-5 flex flex-wrap gap-2">
                {item.includedItems.slice(0, 4).map((included) => (
                  <span key={included} className="rounded-lg bg-white/[0.06] px-2.5 py-1 text-xs font-bold text-white/56">
                    {included}
                  </span>
                ))}
              </div>
              <div className="mt-5 flex items-center justify-between border-t border-white/[0.08] pt-4 text-xs text-white/42">
                <span>{item.visualLevel}</span>
                <span>{item.deliveryCycle}</span>
              </div>
            </div>
          ))}
        </div>

        <div className="rounded-[22px] border border-white/[0.08] bg-black/20 p-5">
          <div className="flex items-center justify-between">
            <h3 className="text-xl font-black text-white">学校要求适配</h3>
            <span className="badge">{requirements.length} Rules</span>
          </div>
          <div className="mt-5 space-y-3">
            {requirements.slice(0, 4).map((item) => (
              <div key={item.id} className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4">
                <div className="font-black text-white">{item.scenario}</div>
                <div className="mt-2 text-sm leading-6 text-white/50">
                  {item.recommendedStack} / {item.recommendedPackage}
                </div>
                <div className="mt-3 flex flex-wrap gap-2">
                  {item.requiredMaterials.slice(0, 3).map((material) => (
                    <span key={material} className="rounded-lg bg-white/[0.06] px-2 py-1 text-xs font-bold text-white/50">
                      {material}
                    </span>
                  ))}
                </div>
              </div>
            ))}
          </div>
          <Link to="/custom" className="mt-5 block">
            <Button block>按学校要求提交需求</Button>
          </Link>
        </div>
      </div>
    </GlassCard>
  );
}

function DashboardPreview() {
  return (
    <div className="h-full rounded-[24px] border border-white/10 bg-black/20 p-4">
      <div className="flex items-center justify-between">
        <div>
          <div className="text-xs text-white/40">订单中心</div>
          <div className="mt-1 text-lg font-black text-white">项目推进看板</div>
        </div>
        <span className="badge">Live</span>
      </div>
      <div className="mt-6 space-y-3">
        {['需求确认', '订金确认', '开发演示', '完整交付'].map((item, index) => (
          <div key={item} className="rounded-2xl border border-white/10 bg-white/[0.04] p-4">
            <div className="flex items-center justify-between text-sm">
              <span className="font-bold text-white">{item}</span>
              <span className="text-white/40">{index < 2 ? '已完成' : '进行中'}</span>
            </div>
            <div className="mt-3 h-2 rounded-full bg-white/[0.06]">
              <div className="h-2 rounded-full bg-white" style={{ width: `${(index + 1) * 22}%` }} />
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
