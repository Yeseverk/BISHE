import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import type { ProjectItem } from '../../lib/catalog';
import { formatPrice } from '../../lib/catalog';
import { addToCart } from '../../lib/cart';
import { trackEvent } from '../../lib/analytics';
import { Button } from '../ui/Button';

interface ProjectCardProps {
  project: ProjectItem;
  compact?: boolean;
}

export default function ProjectCard({ project, compact }: ProjectCardProps) {
  const [added, setAdded] = useState(false);
  const discount = Math.max(0, project.originalPrice - project.price);

  function handleAdd() {
    addToCart(project.id);
    trackEvent({ eventType: 'CTA_CLICK', target: 'add_to_cart', detail: project.id });
    setAdded(true);
    window.setTimeout(() => setAdded(false), 1400);
  }

  return (
    <article className="group overflow-hidden rounded-[22px] border border-slate-200 bg-white shadow-[0_18px_44px_rgba(16,24,40,0.07)] transition duration-300 hover:-translate-y-1 hover:border-blue-200 hover:shadow-[0_28px_70px_rgba(49,87,213,0.13)]">
      <Link to={`/projects/${project.id}`} className="block">
        <div className={compact ? 'p-3' : 'p-4'}>
          <div className="relative overflow-hidden rounded-[18px] border border-slate-200 bg-slate-50">
            <img src={project.cover} alt={project.title} className="aspect-[16/10] w-full object-cover transition duration-500 group-hover:scale-[1.04]" />
            <div className="absolute left-3 top-3 rounded-full bg-slate-950/70 px-2.5 py-1 text-[11px] font-black text-white backdrop-blur">
              {project.category}
            </div>
            <div className="absolute bottom-3 left-3 right-3 flex items-center justify-between gap-2">
              <span className="rounded-full border border-white/70 bg-white/[0.82] px-2.5 py-1 text-[11px] font-black text-slate-600 shadow-sm backdrop-blur">
                {project.duration}
              </span>
              <span className="rounded-full border border-white/70 bg-white/[0.82] px-2.5 py-1 text-[11px] font-black text-slate-600 shadow-sm backdrop-blur">
                {project.rating} 评分
              </span>
            </div>
          </div>
        </div>
        <div className={compact ? 'px-4 pb-4' : 'px-5 pb-5'}>
          <div className="mb-3 flex items-center gap-2">
            <span className="h-2 w-2 rounded-full" style={{ backgroundColor: project.accent }} />
            <span className="text-xs font-bold text-slate-500">{project.subcategory}</span>
            {discount > 0 && !compact && (
              <span className="ml-auto rounded-full bg-amber-50 px-2 py-1 text-[11px] font-black text-amber-700">
                省 {formatPrice(discount)}
              </span>
            )}
          </div>
          <h3 className="line-clamp-2 min-h-[44px] text-[15px] font-black leading-5 text-slate-950">
            {project.title}
          </h3>
          {!compact && <p className="mt-2 line-clamp-2 text-xs leading-5 text-slate-500">{project.description}</p>}
          <div className="mt-3 flex flex-wrap gap-1.5">
            {project.stack.slice(0, 3).map((stack) => (
              <span key={stack} className="rounded-lg border border-slate-200 bg-slate-50 px-2 py-1 text-[11px] font-bold text-slate-600">
                {stack}
              </span>
            ))}
          </div>
          <div className="mt-4 flex items-end justify-between gap-3 border-t border-slate-100 pt-4">
            <div>
              <div className="text-lg font-black text-slate-950">{formatPrice(project.price)}</div>
              <div className="mt-0.5 text-[11px] text-slate-400">
                {project.sold} 成交 · {project.views.toLocaleString('zh-CN')} 浏览
              </div>
            </div>
            <button
              type="button"
              onClick={(event) => {
                event.preventDefault();
                handleAdd();
              }}
              className={
                added
                  ? 'flex h-9 min-w-[58px] items-center justify-center rounded-xl border border-slate-950 bg-slate-950 px-2 text-xs font-black text-white transition'
                  : 'flex h-9 min-w-[58px] items-center justify-center rounded-xl border border-slate-200 bg-white px-3 text-xs font-black text-slate-700 transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-700'
              }
              aria-label="加入意向单"
            >
              {added ? '已加' : '加入'}
            </button>
          </div>
        </div>
      </Link>
    </article>
  );
}

export function ProjectCta({ project }: { project: ProjectItem }) {
  const navigate = useNavigate();
  const [added, setAdded] = useState(false);

  function handleAdd() {
    addToCart(project.id);
    setAdded(true);
    window.setTimeout(() => setAdded(false), 1400);
  }

  return (
    <div className="flex gap-3">
      <Button block onClick={handleAdd}>
        {added ? '已加入意向单' : '加入意向单'}
      </Button>
      <Button
        block
        variant="secondary"
        onClick={() => {
          addToCart(project.id);
          trackEvent({ eventType: 'CTA_CLICK', target: 'quote_from_detail', detail: project.id });
          navigate('/cart');
        }}
      >
        去沟通报价
      </Button>
    </div>
  );
}
