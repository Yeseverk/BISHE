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

  function handleAdd() {
    addToCart(project.id);
    trackEvent({ eventType: 'CTA_CLICK', target: 'add_to_cart', detail: project.id });
    setAdded(true);
    window.setTimeout(() => setAdded(false), 1400);
  }

  return (
    <article className="market-panel group overflow-hidden rounded-[20px] transition duration-200 hover:-translate-y-1 hover:border-white/20">
      <Link to={`/projects/${project.id}`} className="block">
        <div className={compact ? 'p-3' : 'p-4'}>
          <div className="relative overflow-hidden rounded-[16px] border border-white/10 bg-[#0d1420]">
            <img src={project.cover} alt={project.title} className="aspect-[16/10] w-full object-cover opacity-90 transition duration-300 group-hover:scale-[1.03]" />
            <div className="absolute left-3 top-3 rounded-full border border-white/10 bg-black/45 px-2.5 py-1 text-[11px] font-bold text-white/88 backdrop-blur">
              {project.category}
            </div>
          </div>
        </div>
        <div className={compact ? 'px-4 pb-4' : 'px-5 pb-5'}>
          <h3 className="line-clamp-2 min-h-[44px] text-sm font-bold leading-5 text-white">
            {project.title}
          </h3>
          {!compact && <p className="mt-2 line-clamp-2 text-xs leading-5 text-white/48">{project.description}</p>}
          <div className="mt-3 flex flex-wrap gap-1.5">
            {project.stack.slice(0, 3).map((stack) => (
              <span key={stack} className="rounded-lg bg-white/[0.06] px-2 py-1 text-[11px] font-semibold text-white/58">
                {stack}
              </span>
            ))}
          </div>
          <div className="mt-4 flex items-center justify-between">
            <div>
              <div className="text-lg font-black text-white">{formatPrice(project.price)}</div>
              <div className="mt-0.5 text-[11px] text-white/38">
                {project.views.toLocaleString('zh-CN')} 浏览 · {project.rating}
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
                  ? 'flex h-9 min-w-9 items-center justify-center rounded-xl border border-white bg-white px-2 text-xs font-black text-black transition'
                  : 'flex h-9 w-9 items-center justify-center rounded-xl border border-white/10 bg-white/[0.05] text-white/72 transition hover:bg-white hover:text-black'
              }
              aria-label="加入意向单"
            >
              {added ? '已加' : '+'}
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
      <Button
        block
        onClick={handleAdd}
      >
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
