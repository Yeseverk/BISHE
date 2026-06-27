import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import Container from '../components/ui/Container';
import ProjectCard from '../components/market/ProjectCard';
import { Button } from '../components/ui/Button';
import { CATEGORIES, PROJECTS } from '../lib/catalog';

const priceRanges = [
  { label: '全部价格', min: 0, max: Infinity },
  { label: '¥0-200', min: 0, max: 200 },
  { label: '¥200-300', min: 200, max: 300 },
  { label: '¥300+', min: 300, max: Infinity },
];

const sortOptions = [
  { label: '综合推荐', value: 'recommend' },
  { label: '销量优先', value: 'sold' },
  { label: '评分最高', value: 'rating' },
  { label: '价格从低到高', value: 'priceAsc' },
  { label: '价格从高到低', value: 'priceDesc' },
] as const;

type SortValue = (typeof sortOptions)[number]['value'];

export default function CasePage() {
  const [category, setCategory] = useState('全部');
  const [range, setRange] = useState(priceRanges[0]);
  const [keyword, setKeyword] = useState('');
  const [sort, setSort] = useState<SortValue>('recommend');

  const categoryCounts = useMemo(() => {
    const counts = new Map<string, number>();
    CATEGORIES.forEach((item) => counts.set(item, item === '全部' ? PROJECTS.length : 0));
    PROJECTS.forEach((project) => {
      counts.set(project.category, (counts.get(project.category) || 0) + 1);
    });
    return counts;
  }, []);

  const projects = useMemo(() => {
    const q = keyword.trim().toLowerCase();
    const filtered = PROJECTS.filter((project) => category === '全部' || project.category === category)
      .filter((project) => project.price >= range.min && project.price < range.max)
      .filter((project) => {
        if (!q) return true;
        const haystack = [
          project.title,
          project.category,
          project.subcategory,
          project.description,
          ...project.stack,
          ...project.modules,
        ].join(' ').toLowerCase();
        return haystack.includes(q);
      });

    return [...filtered].sort((a, b) => {
      if (sort === 'sold') return b.sold - a.sold;
      if (sort === 'rating') return b.rating - a.rating;
      if (sort === 'priceAsc') return a.price - b.price;
      if (sort === 'priceDesc') return b.price - a.price;
      return b.sold * b.rating + b.views / 100 - (a.sold * a.rating + a.views / 100);
    });
  }, [category, keyword, range, sort]);

  const hasFilter = keyword || category !== '全部' || range.label !== '全部价格';

  return (
    <div className="py-10">
      <Container>
        <section className="commerce-surface overflow-hidden rounded-[30px]">
          <div className="grid gap-8 p-7 lg:grid-cols-[1fr_360px] lg:p-9">
            <div>
              <span className="eyebrow">Project Marketplace</span>
              <h1 className="mt-5 max-w-2xl text-4xl font-black leading-tight text-slate-950 sm:text-5xl">
                按技术栈、预算和答辩场景快速选型
              </h1>
              <p className="mt-4 max-w-2xl text-sm leading-7 text-slate-600">
                项目不是简单陈列，重点是能不能讲清业务链路、能不能本地跑通、能不能按学校要求二次沟通。
              </p>
            </div>
            <div className="grid grid-cols-3 gap-2 lg:grid-cols-1 lg:gap-3">
              <MarketMetric value={String(PROJECTS.length)} label="可选项目" />
              <MarketMetric value={`${Math.max(...PROJECTS.map((item) => item.rating)).toFixed(1)}`} label="最高评分" />
              <MarketMetric value={`${PROJECTS.reduce((sum, item) => sum + item.sold, 0)}`} label="累计成交" />
            </div>
          </div>
        </section>

        <div className="mt-6 grid gap-6 lg:grid-cols-[260px_1fr]">
          <aside className="commerce-surface h-max rounded-[24px] p-4 lg:sticky lg:top-24">
            <div className="flex items-center justify-between">
              <div className="text-sm font-black text-slate-950">筛选项目</div>
              {hasFilter && (
                <button
                  type="button"
                  onClick={() => {
                    setCategory('全部');
                    setRange(priceRanges[0]);
                    setKeyword('');
                  }}
                  className="rounded-full px-2 py-1 text-xs font-bold text-slate-400 hover:bg-slate-100 hover:text-slate-950"
                >
                  重置
                </button>
              )}
            </div>

            <div className="mt-5">
              <label className="mb-2 block text-xs font-black uppercase text-slate-400">Keyword</label>
              <input
                value={keyword}
                onChange={(event) => setKeyword(event.target.value)}
                className="field h-11 px-4"
                placeholder="搜索技术栈或功能"
              />
            </div>

            <div className="mt-7 text-sm font-black text-slate-950">分类目录</div>
            <div className="mt-4 space-y-1">
              {CATEGORIES.map((item) => (
                <button
                  key={item}
                  onClick={() => setCategory(item)}
                  className={`flex w-full items-center justify-between rounded-xl px-3 py-2 text-left text-sm font-bold transition ${
                    category === item ? 'bg-slate-950 text-white' : 'text-slate-600 hover:bg-slate-100 hover:text-slate-950'
                  }`}
                >
                  <span>{item}</span>
                  <span className={category === item ? 'text-white/62' : 'text-slate-400'}>{categoryCounts.get(item) || 0}</span>
                </button>
              ))}
            </div>

            <div className="mt-7 text-sm font-black text-slate-950">价格筛选</div>
            <div className="mt-4 grid grid-cols-2 gap-2 lg:grid-cols-1">
              {priceRanges.map((item) => (
                <button
                  key={item.label}
                  onClick={() => setRange(item)}
                  className={`rounded-xl px-3 py-2 text-left text-sm font-bold transition ${
                    range.label === item.label ? 'border border-blue-200 bg-blue-50 text-blue-700' : 'border border-slate-200 bg-white text-slate-500 hover:bg-slate-50 hover:text-slate-950'
                  }`}
                >
                  {item.label}
                </button>
              ))}
            </div>
          </aside>

          <section>
            <div className="mb-5 commerce-surface rounded-[22px] p-3">
              <div className="flex flex-col gap-3 xl:flex-row xl:items-center">
                <div className="rounded-xl bg-slate-100 px-4 py-3 text-sm font-bold text-slate-600">
                  共 {projects.length} 个项目
                </div>
                <div className="flex flex-1 flex-wrap gap-2">
                  {sortOptions.map((item) => (
                    <button
                      key={item.value}
                      type="button"
                      onClick={() => setSort(item.value)}
                      className={`rounded-xl px-3 py-2 text-sm font-bold transition ${
                        sort === item.value ? 'bg-slate-950 text-white' : 'bg-white text-slate-500 ring-1 ring-slate-200 hover:bg-slate-50 hover:text-slate-950'
                      }`}
                    >
                      {item.label}
                    </button>
                  ))}
                </div>
                <Link to="/custom">
                  <Button variant="soft">没有合适的，走定制</Button>
                </Link>
              </div>
              {hasFilter && (
                <div className="mt-3 flex flex-wrap items-center gap-2 border-t border-slate-200 pt-3 text-xs text-slate-500">
                  <span>当前筛选</span>
                  <span className="badge">{category}</span>
                  <span className="badge">{range.label}</span>
                  {keyword && <span className="badge">关键词：{keyword}</span>}
                </div>
              )}
            </div>

            <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
              {projects.map((project) => (
                <ProjectCard key={project.id} project={project} />
              ))}
            </div>

            {projects.length === 0 && (
              <div className="commerce-surface rounded-[24px] p-12 text-center">
                <div className="text-lg font-black text-slate-950">没有匹配项目</div>
                <p className="mt-2 text-sm text-slate-500">可以切换筛选条件，或走单独定制。</p>
                <Link to="/custom" className="mt-6 inline-flex">
                  <Button>提交定制需求</Button>
                </Link>
              </div>
            )}
          </section>
        </div>
      </Container>
    </div>
  );
}

function MarketMetric({ value, label }: { value: string; label: string }) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-3 shadow-sm sm:p-4">
      <div className="text-xl font-black text-slate-950 sm:text-2xl">{value}</div>
      <div className="mt-1 text-xs text-slate-500 sm:text-sm">{label}</div>
    </div>
  );
}
