import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import Container from '../components/ui/Container';
import ProjectCard from '../components/market/ProjectCard';
import { Button } from '../components/ui/Button';
import { CATEGORIES, PROJECTS } from '../lib/catalog';

const priceRanges = [
  { label: '全部价格', min: 0, max: Infinity },
  { label: '0-200', min: 0, max: 200 },
  { label: '200-300', min: 200, max: 300 },
  { label: '300+', min: 300, max: Infinity },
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

  return (
    <div className="py-10">
      <Container>
        <div className="market-panel rounded-[28px] p-8 text-center">
          <span className="badge">All Projects</span>
          <h1 className="mt-4 text-4xl font-black tracking-tight text-white">全部项目</h1>
          <p className="mx-auto mt-3 max-w-xl text-sm leading-6 text-white/50">
            按学校要求、技术栈、预算和展示效果筛选项目。需要改题目、改技术栈或加功能，可以加入意向单后沟通。
          </p>
        </div>

        <div className="mt-6 grid gap-6 lg:grid-cols-[220px_1fr]">
          <aside className="market-panel h-max rounded-[24px] p-4 lg:sticky lg:top-24">
            <div className="text-sm font-black text-white">分类目录</div>
            <div className="mt-4 space-y-1">
              {CATEGORIES.map((item) => (
                <button
                  key={item}
                  onClick={() => setCategory(item)}
                  className={`flex w-full items-center justify-between rounded-xl px-3 py-2 text-left text-sm transition ${
                    category === item ? 'bg-white text-black' : 'text-white/58 hover:bg-white/[0.06] hover:text-white'
                  }`}
                >
                  <span>{item}</span>
                  <span className={category === item ? 'text-black/45' : 'text-white/32'}>{categoryCounts.get(item) || 0}</span>
                </button>
              ))}
            </div>

            <div className="mt-7 text-sm font-black text-white">价格筛选</div>
            <div className="mt-4 space-y-1">
              {priceRanges.map((item) => (
                <button
                  key={item.label}
                  onClick={() => setRange(item)}
                  className={`block w-full rounded-xl px-3 py-2 text-left text-sm transition ${
                    range.label === item.label ? 'bg-white/[0.1] text-white' : 'text-white/50 hover:bg-white/[0.06] hover:text-white'
                  }`}
                >
                  {item.label}
                </button>
              ))}
            </div>
          </aside>

          <section>
            <div className="mb-5 rounded-[20px] border border-white/[0.08] bg-white/[0.035] p-3">
              <div className="flex flex-col gap-3 xl:flex-row xl:items-center">
              <input
                value={keyword}
                onChange={(event) => setKeyword(event.target.value)}
                className="field h-11 flex-1 px-4"
                placeholder="搜索项目名称、技术栈或功能模块"
              />
              <div className="flex flex-wrap gap-2">
                {sortOptions.map((item) => (
                  <button
                    key={item.value}
                    type="button"
                    onClick={() => setSort(item.value)}
                    className={`rounded-xl px-3 py-2 text-sm font-bold transition ${
                      sort === item.value ? 'bg-white text-black' : 'bg-white/[0.05] text-white/52 hover:bg-white/[0.08] hover:text-white'
                    }`}
                  >
                    {item.label}
                  </button>
                ))}
              </div>
              <div className="rounded-xl bg-white/[0.05] px-4 py-3 text-sm font-semibold text-white/58">
                共 {projects.length} 个项目
              </div>
              </div>
              {(keyword || category !== '全部' || range.label !== '全部价格') && (
                <div className="mt-3 flex flex-wrap items-center gap-2 border-t border-white/[0.06] pt-3 text-xs text-white/45">
                  <span>当前筛选</span>
                  <span className="badge">{category}</span>
                  <span className="badge">{range.label}</span>
                  {keyword && <span className="badge">关键词：{keyword}</span>}
                  <button
                    type="button"
                    onClick={() => {
                      setCategory('全部');
                      setRange(priceRanges[0]);
                      setKeyword('');
                    }}
                    className="rounded-full px-2 py-1 font-bold text-white/45 hover:bg-white/[0.06] hover:text-white"
                  >
                    清空
                  </button>
                </div>
              )}
            </div>

            <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
              {projects.map((project) => (
                <ProjectCard key={project.id} project={project} />
              ))}
            </div>

            {projects.length === 0 && (
              <div className="market-panel rounded-[24px] p-12 text-center">
                <div className="text-lg font-black text-white">没有匹配项目</div>
                <p className="mt-2 text-sm text-white/50">可以切换筛选条件，或走单独定制。</p>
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
