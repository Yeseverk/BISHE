import { useEffect, useState, type ReactNode } from 'react';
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

const proofPoints = [
  ['真实编号', '需求、订单、支付单全部回到后端状态源'],
  ['人工确认', '先确认范围、报价、排期，再进入收款'],
  ['可答辩', '源码、数据库、运行说明和讲解材料成套交付'],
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
    <div className="pb-20">
      <Hero />

      <Container className="-mt-8">
        <TrustBar source={catalogSource} />
      </Container>

      <Container className="mt-16">
        <SectionIntro
          eyebrow="Featured Projects"
          title="先选能跑通、能讲清、能成交的项目"
          text="每个项目都围绕答辩可讲性、源码完整度和后续定制空间组织，而不是简单堆截图。"
          action={<Link to="/projects"><Button variant="secondary">查看全部项目</Button></Link>}
        />
        <div className="mt-6 grid gap-5 md:grid-cols-3">
          {featured.map((project) => (
            <ProjectCard key={project.id} project={project} />
          ))}
        </div>
      </Container>

      <Container className="mt-16">
        <div className="grid gap-5 lg:grid-cols-[0.95fr_1.05fr]">
          <ConversionBoard />
          <ServiceBoard />
        </div>
      </Container>

      <Container className="mt-16">
        <PackageBoard packages={packages} requirements={requirements} source={catalogSource} />
      </Container>

      <Container className="mt-16">
        <AdvisorPanel />
      </Container>
    </div>
  );
}

function Hero() {
  return (
    <section className="relative overflow-hidden">
      <Container className="grid min-h-[690px] items-center gap-12 py-14 lg:grid-cols-[0.92fr_1.08fr] lg:py-20">
        <div className="relative z-10">
          <span className="eyebrow">HK Command Center</span>
          <h1 className="mt-6 max-w-2xl text-[40px] font-black leading-[1.06] text-slate-950 sm:text-6xl sm:leading-[1.04] lg:text-[64px]">
            毕业设计服务平台
            <span className="premium-text block">像真产品一样成交</span>
          </h1>
          <p className="mt-6 max-w-xl text-base leading-8 text-slate-600">
            白底 SaaS 级前台，承接项目选型、需求收集、订单推进和资料交付。视觉更像真实商业产品，链路仍然回到后端状态源。
          </p>
          <div className="mt-8 flex flex-wrap gap-3">
            <Link to="/projects">
              <Button size="lg">浏览项目商城</Button>
            </Link>
            <Link to="/custom">
              <Button size="lg" variant="secondary">提交学校要求</Button>
            </Link>
          </div>
          <div className="mt-8 grid max-w-2xl gap-3 sm:grid-cols-3">
            {proofPoints.map(([title, desc]) => (
              <div key={title} className="rounded-2xl border border-slate-200 bg-white/80 p-4 shadow-sm">
                <div className="text-sm font-black text-slate-950">{title}</div>
                <div className="mt-2 text-xs leading-5 text-slate-500">{desc}</div>
              </div>
            ))}
          </div>
        </div>
        <HeroConsole />
      </Container>
    </section>
  );
}

function HeroConsole() {
  return (
    <div className="relative">
      <div className="overflow-hidden rounded-[34px] border border-slate-200 bg-white p-3 shadow-[0_34px_90px_rgba(16,24,40,0.14)]">
        <div className="relative overflow-hidden rounded-[28px] bg-slate-100">
          <img
            src="/images/hk-hero-workspace.png"
            alt="毕业设计项目交付工作台"
            className="aspect-[16/10] w-full object-cover"
          />
          <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-slate-950/[0.72] via-slate-950/[0.14] to-transparent p-4 sm:p-5">
            <div className="flex flex-wrap items-end justify-between gap-3 sm:gap-4">
              <div>
                <div className="inline-flex rounded-full border border-white/30 bg-white/[0.18] px-3 py-1 text-xs font-black text-white backdrop-blur">
                  Project Concierge
                </div>
                <div className="mt-3 text-xl font-black text-white sm:text-2xl">需求、源码、资料一屏收束</div>
              </div>
              <div className="hidden rounded-2xl border border-white/30 bg-white/[0.88] p-4 shadow-lg backdrop-blur sm:block">
                <div className="text-3xl font-black text-slate-950">18</div>
                <div className="mt-1 text-xs font-bold text-slate-500">条需求待顾问确认</div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

function TrustBar({ source }: { source: 'backend' | 'fallback' }) {
  return (
    <div className="commerce-surface rounded-[24px] p-3">
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
        {HOME_STATS.map((stat) => (
          <div key={stat.label} className="rounded-2xl bg-slate-50 p-4">
            <div className="text-2xl font-black text-slate-950">{stat.value}</div>
            <div className="mt-1 text-sm text-slate-500">{stat.label}</div>
          </div>
        ))}
        <div className="rounded-2xl border border-emerald-200 bg-emerald-50 p-4">
          <div className="text-2xl font-black text-emerald-700">{source === 'backend' ? 'Live' : 'Local'}</div>
          <div className="mt-1 text-sm text-slate-500">套餐数据源</div>
        </div>
      </div>
    </div>
  );
}

function SectionIntro({
  eyebrow,
  title,
  text,
  action,
}: {
  eyebrow: string;
  title: string;
  text: string;
  action?: ReactNode;
}) {
  return (
    <div className="flex flex-col gap-5 sm:flex-row sm:items-end sm:justify-between">
      <div>
        <span className="eyebrow">{eyebrow}</span>
        <h2 className="mt-4 max-w-2xl text-3xl font-black leading-tight text-slate-950 sm:text-4xl">{title}</h2>
        <p className="mt-3 max-w-2xl text-sm leading-7 text-slate-600">{text}</p>
      </div>
      {action}
    </div>
  );
}

function ConversionBoard() {
  const steps = [
    { label: '选择项目', desc: '用项目库先确定题材、预算和技术路线。' },
    { label: '提交意向', desc: '补充联系方式、学校要求和交付时间。' },
    { label: '顾问确认', desc: '人工确认边界、报价、排期和付款备注。' },
    { label: '后台推进', desc: '订单、支付、资料和售后回到服务端状态。' },
  ];

  return (
    <GlassCard className="h-full overflow-hidden p-0">
      <div className="border-b border-slate-200 p-7">
        <span className="eyebrow">Commercial Flow</span>
        <h2 className="mt-5 text-3xl font-black leading-tight text-slate-950">转化链路清楚，成交动作克制</h2>
        <p className="mt-3 text-sm leading-7 text-slate-600">
          先确认范围再付款，避免前台为了好看做假成功。演示时能讲清商业闭环，也能解释当前支付策略。
        </p>
      </div>
      <div className="grid gap-3 p-5 sm:grid-cols-2">
        {steps.map((step, index) => (
          <div key={step.label} className="rounded-2xl border border-slate-200 bg-slate-50 p-5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-black uppercase text-slate-400">Step {index + 1}</span>
              <span className="flex h-8 w-8 items-center justify-center rounded-full bg-slate-950 text-xs font-black text-white">
                {index + 1}
              </span>
            </div>
            <h3 className="mt-5 text-lg font-black text-slate-950">{step.label}</h3>
            <p className="mt-2 text-sm leading-6 text-slate-500">{step.desc}</p>
          </div>
        ))}
      </div>
    </GlassCard>
  );
}

function ServiceBoard() {
  return (
    <GlassCard className="h-full overflow-hidden p-0">
      <div className="p-7">
        <span className="eyebrow">Delivery Quality</span>
        <h2 className="mt-5 text-3xl font-black leading-tight text-slate-950">交付承诺要能落到订单状态里</h2>
      </div>
      <div className="px-5">
        <img
          src="/images/hk-advisor-workflow.png"
          alt="顾问协作和项目流程确认"
          className="aspect-[16/8] w-full rounded-[22px] border border-slate-200 object-cover shadow-sm"
        />
      </div>
      <div className="grid gap-3 p-5 sm:grid-cols-2">
        {SERVICE_POINTS.map((point, index) => (
          <div key={point.title} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-slate-950 text-sm font-black text-white">
              0{index + 1}
            </div>
            <h3 className="mt-4 text-base font-black text-slate-950">{point.title}</h3>
            <p className="mt-2 text-sm leading-6 text-slate-500">{point.desc}</p>
          </div>
        ))}
      </div>
    </GlassCard>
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
      <div className="border-b border-slate-200 p-7 lg:p-9">
        <div className="flex flex-wrap items-end justify-between gap-4">
          <div>
            <span className="eyebrow">Service Matrix</span>
            <h2 className="mt-5 text-3xl font-black leading-tight text-slate-950 sm:text-4xl">按学校要求和预算匹配服务方案</h2>
            <p className="mt-3 max-w-2xl text-sm leading-7 text-slate-600">
              套餐、边界和学校规则来自后端公开配置。前台只负责呈现和转化，最终报价仍由顾问结合真实需求确认。
            </p>
          </div>
          <span className="badge">{source === 'backend' ? 'Backend Live' : 'Local Fallback'}</span>
        </div>
      </div>

      <div className="grid gap-5 p-5 lg:grid-cols-[1.1fr_0.9fr] lg:p-7">
        <div className="grid gap-4 md:grid-cols-2">
          {packages.slice(0, 4).map((item) => (
            <div key={item.id} className="rounded-[22px] border border-slate-200 bg-white p-5 shadow-sm">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <span className="badge">{item.badge || '方案'}</span>
                  <h3 className="mt-4 text-xl font-black text-slate-950">{item.name}</h3>
                  <p className="mt-2 text-sm text-slate-500">{item.targetUser}</p>
                </div>
                <div className="text-right">
                  <div className="text-2xl font-black text-slate-950">¥{Number(item.anchorPrice || 0).toLocaleString('zh-CN')}</div>
                  <div className="mt-1 text-xs text-slate-400">订金 {Math.round(Number(item.depositRate || 0) * 100)}%</div>
                </div>
              </div>
              <p className="mt-4 min-h-[48px] text-sm leading-6 text-slate-600">{item.description}</p>
              <div className="mt-5 flex flex-wrap gap-2">
                {item.includedItems.slice(0, 4).map((included) => (
                  <span key={included} className="rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1 text-xs font-bold text-slate-600">
                    {included}
                  </span>
                ))}
              </div>
              <div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-4 text-xs text-slate-400">
                <span>{item.visualLevel}</span>
                <span>{item.deliveryCycle}</span>
              </div>
            </div>
          ))}
        </div>

        <div className="rounded-[22px] border border-slate-200 bg-slate-50 p-5">
          <div className="flex items-center justify-between">
            <h3 className="text-xl font-black text-slate-950">学校要求适配</h3>
            <span className="badge">{requirements.length} Rules</span>
          </div>
          <div className="mt-5 space-y-3">
            {requirements.slice(0, 4).map((item) => (
              <div key={item.id} className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
                <div className="font-black text-slate-950">{item.scenario}</div>
                <div className="mt-2 text-sm leading-6 text-slate-600">
                  {item.recommendedStack} / {item.recommendedPackage}
                </div>
                <div className="mt-3 flex flex-wrap gap-2">
                  {item.requiredMaterials.slice(0, 3).map((material) => (
                    <span key={material} className="rounded-lg bg-slate-100 px-2 py-1 text-xs font-bold text-slate-500">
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

function AdvisorPanel() {
  return (
    <GlassCard className="grid overflow-hidden lg:grid-cols-[0.9fr_1.1fr]">
      <div className="p-7 lg:p-10">
        <span className="eyebrow">Advisor Console</span>
        <h2 className="mt-5 text-3xl font-black leading-tight text-slate-950 sm:text-4xl">让演示像一套真的服务平台</h2>
        <p className="mt-4 max-w-xl text-sm leading-7 text-slate-600">
          订单进度、付款记录、交付资料和售后工单都能在学生端串起来。现在是本地单机，也已经保留正式上线该有的链路边界。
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
      <div className="relative min-h-[340px] border-t border-slate-200 bg-slate-50 p-5 lg:border-l lg:border-t-0">
        <img
          src="/images/hk-deliverables-package.png"
          alt="项目源码和交付资料包"
          className="h-full min-h-[300px] w-full rounded-[24px] border border-slate-200 object-cover shadow-sm"
        />
      </div>
    </GlassCard>
  );
}
