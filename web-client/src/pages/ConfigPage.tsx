import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import Container from '../components/ui/Container';
import GlassCard from '../components/ui/GlassCard';
import { Button } from '../components/ui/Button';
import { fetchLeadOptions, submitLead, type LeadOptions, type LeadResult } from '../lib/services';
import { trackEvent } from '../lib/analytics';

const fallbackOptions: LeadOptions = {
  projectTypes: ['校园服务平台', '在线考试系统', '图书馆管理系统', '校园二手交易平台', '宿舍报修系统'],
  visualStyles: ['深色商业化项目商城风', '学院蓝专业风', '极简白色管理风', '科技数据风'],
  techStacks: ['Spring Boot + Vue + MySQL', 'Spring Boot + Thymeleaf + MySQL', 'SSM + JSP + MySQL', '学校指定技术栈'],
  modules: ['登录注册', '用户中心', '后台管理', '订单管理', '数据统计', '文件上传', '消息通知', '权限控制'],
  deliverables: ['源码', '数据库SQL', '运行说明', '答辩PPT', '论文结构建议', '部署指导'],
};

export default function ConfigPage() {
  const [projectType, setProjectType] = useState('校园服务平台');
  const [techStack, setTechStack] = useState('Spring Boot + Vue + MySQL');
  const [visualStyle, setVisualStyle] = useState('深色商业化项目商城风');
  const [contact, setContact] = useState('');
  const [deadline, setDeadline] = useState('');
  const [budgetIntent, setBudgetIntent] = useState('');
  const [schoolRequirement, setSchoolRequirement] = useState('');
  const [options, setOptions] = useState<LeadOptions>(fallbackOptions);
  const [optionsSource, setOptionsSource] = useState<'fallback' | 'backend'>('fallback');
  const [modules, setModules] = useState<string[]>(fallbackOptions.modules.slice(0, 3));
  const [deliverables, setDeliverables] = useState<string[]>(fallbackOptions.deliverables.slice(0, 2));
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [result, setResult] = useState<LeadResult | null>(null);

  useEffect(() => {
    let alive = true;
    fetchLeadOptions()
      .then((data) => {
        if (!alive) return;
        const next = normalizeOptions(data);
        setOptions(next);
        setOptionsSource('backend');
        setModules((current) => (sameItems(current, fallbackOptions.modules.slice(0, 3)) ? next.modules.slice(0, 3) : current));
        setDeliverables((current) => (
          sameItems(current, fallbackOptions.deliverables.slice(0, 2)) ? next.deliverables.slice(0, 2) : current
        ));
      })
      .catch(() => {
        if (!alive) return;
        setOptions(fallbackOptions);
        setOptionsSource('fallback');
      });
    return () => {
      alive = false;
    };
  }, []);

  const toggle = (value: string, list: string[], setter: (value: string[]) => void, min: number) => {
    if (list.includes(value)) {
      if (list.length <= min) return;
      setter(list.filter((item) => item !== value));
    } else {
      setter([...list, value]);
    }
  };

  async function handleSubmit() {
    if (!contact.trim()) {
      setError('请填写手机号或邮箱');
      return;
    }
    setLoading(true);
    setError('');
    setResult(null);
    try {
      const created = await submitLead({
        projectType: projectType.trim(),
        visualStyle: visualStyle.trim(),
        techStack: techStack.trim(),
        modules,
        deliverables,
        deadline: deadline.trim(),
        budgetIntent: budgetIntent.trim(),
        schoolRequirement: schoolRequirement.trim(),
        contact: contact.trim(),
      });
      trackEvent({ eventType: 'FORM_SUBMIT', target: 'custom_lead', detail: created.id });
      setResult(created);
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
        <div className="grid gap-6 lg:grid-cols-[0.9fr_1.1fr]">
          <GlassCard className="p-8 lg:sticky lg:top-24 lg:self-start">
            <span className="badge">Custom Request</span>
            <h1 className="mt-4 text-4xl font-black tracking-tight text-slate-950">单独设计你的项目方案</h1>
            <p className="mt-4 text-sm leading-7 text-slate-600">
              如果项目商城里没有完全匹配的题目，直接提交你的学校要求。后端会创建真实线索，顾问按编号与你沟通。
            </p>
            <div className="mt-6 grid grid-cols-3 gap-2 sm:gap-3">
              <MiniStat value={options.projectTypes.length} label="方向模板" />
              <MiniStat value={options.modules.length} label="功能选项" />
              <MiniStat value={optionsSource === 'backend' ? 'Live' : 'Local'} label="配置来源" />
            </div>
            {result && (
              <div className="mt-6 rounded-2xl border border-[var(--success)]/30 bg-[var(--success)]/10 p-5">
                <span className="badge">Lead Created</span>
                <div className="mt-3 text-xl font-black text-slate-950">需求已创建：{result.id}</div>
                <p className="mt-2 text-sm leading-6 text-slate-600">请保存编号，后续可用同一联系方式登录账户中心查看进度。</p>
                <div className="mt-4 flex flex-wrap gap-3">
                  <Link to="/account">
                    <Button variant="secondary">打开账户中心</Button>
                  </Link>
                  <Link to="/projects">
                    <Button variant="soft">浏览现成项目</Button>
                  </Link>
                </div>
              </div>
            )}
          </GlassCard>

          <GlassCard className="p-6">
            <div className="grid gap-4 md:grid-cols-2">
              <Field label="项目方向" value={projectType} onChange={setProjectType} placeholder="例如 在线考试系统" />
              <Field label="技术路线" value={techStack} onChange={setTechStack} placeholder="Spring Boot + Vue + MySQL" />
              <Field label="视觉风格" value={visualStyle} onChange={setVisualStyle} placeholder="深色商业化 / 浅色极简" />
              <Field label="联系方式" value={contact} onChange={setContact} placeholder="手机号或邮箱" />
              <Field label="截止时间" value={deadline} onChange={setDeadline} placeholder="例如 7天内" />
              <Field label="预算意向" value={budgetIntent} onChange={setBudgetIntent} placeholder="例如 500-1000" />
            </div>

            <OptionStrip title="推荐方向" items={options.projectTypes} selected={projectType} onSelect={setProjectType} />
            <OptionStrip title="推荐技术路线" items={options.techStacks} selected={techStack} onSelect={setTechStack} />
            <OptionStrip title="推荐视觉风格" items={options.visualStyles} selected={visualStyle} onSelect={setVisualStyle} />

            <ChoiceGroup
              title="功能模块"
              items={options.modules}
              selected={modules}
              onToggle={(item) => toggle(item, modules, setModules, 3)}
            />
            <ChoiceGroup
              title="交付材料"
              items={options.deliverables}
              selected={deliverables}
              onToggle={(item) => toggle(item, deliverables, setDeliverables, 2)}
            />

            <label className="mt-5 block">
              <span className="mb-2 block text-sm font-bold text-slate-700">学校要求</span>
              <textarea
                className="field min-h-[120px] px-3 py-3"
                value={schoolRequirement}
                onChange={(event) => setSchoolRequirement(event.target.value)}
                placeholder="老师要求、论文材料、页面数量、特殊功能等"
              />
            </label>

            {error && <div className="mt-4 rounded-xl border border-[var(--danger)]/30 bg-[var(--danger)]/10 p-3 text-sm text-[var(--danger)]">{error}</div>}
            <Button className="mt-6" size="lg" block disabled={loading} onClick={handleSubmit}>
              {loading ? '提交中...' : '提交需求'}
            </Button>
          </GlassCard>
        </div>
      </Container>
    </div>
  );
}

function Field({ label, value, onChange, placeholder }: {
  label: string;
  value: string;
  onChange: (value: string) => void;
  placeholder: string;
}) {
  return (
    <label className="block">
      <span className="mb-2 block text-sm font-bold text-slate-700">{label}</span>
      <input className="field h-11 px-3" value={value} onChange={(event) => onChange(event.target.value)} placeholder={placeholder} />
    </label>
  );
}

function OptionStrip({ title, items, selected, onSelect }: {
  title: string;
  items: string[];
  selected: string;
  onSelect: (value: string) => void;
}) {
  return (
    <div className="mt-5">
      <div className="text-sm font-bold text-slate-700">{title}</div>
      <div className="mt-3 flex flex-wrap gap-2">
        {items.slice(0, 8).map((item) => (
          <button
            key={item}
            type="button"
            onClick={() => onSelect(item)}
            className={`rounded-xl border px-3 py-2 text-xs font-bold transition ${
              selected === item
                ? 'border-slate-950 bg-slate-950 text-white'
                : 'border-slate-200 bg-white text-slate-500 hover:border-blue-200 hover:bg-blue-50 hover:text-blue-700'
            }`}
          >
            {item}
          </button>
        ))}
      </div>
    </div>
  );
}

function ChoiceGroup({ title, items, selected, onToggle }: {
  title: string;
  items: string[];
  selected: string[];
  onToggle: (item: string) => void;
}) {
  return (
    <div className="mt-5">
      <div className="text-sm font-bold text-slate-700">{title}</div>
      <div className="mt-3 flex flex-wrap gap-2">
        {items.map((item) => (
          <button
            key={item}
            type="button"
            onClick={() => onToggle(item)}
            className={`rounded-xl border px-3 py-2 text-sm font-bold transition ${
              selected.includes(item)
                ? 'border-slate-950 bg-slate-950 text-white'
                : 'border-slate-200 bg-white text-slate-500 hover:border-blue-200 hover:bg-blue-50 hover:text-blue-700'
            }`}
          >
            {item}
          </button>
        ))}
      </div>
    </div>
  );
}

function MiniStat({ value, label }: { value: string | number; label: string }) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-3 shadow-sm sm:p-4">
      <div className="text-xl font-black text-slate-950">{value}</div>
      <div className="mt-1 text-xs text-slate-500">{label}</div>
    </div>
  );
}

function normalizeOptions(data: LeadOptions): LeadOptions {
  return {
    projectTypes: nonEmpty(data.projectTypes, fallbackOptions.projectTypes),
    visualStyles: nonEmpty(data.visualStyles, fallbackOptions.visualStyles),
    techStacks: nonEmpty(data.techStacks, fallbackOptions.techStacks),
    modules: nonEmpty(data.modules, fallbackOptions.modules),
    deliverables: nonEmpty(data.deliverables, fallbackOptions.deliverables),
  };
}

function nonEmpty(values: string[] | undefined, fallback: string[]) {
  const cleaned = Array.isArray(values)
    ? values.map((item) => item.trim()).filter(Boolean)
    : [];
  return cleaned.length > 0 ? Array.from(new Set(cleaned)) : fallback;
}

function sameItems(left: string[], right: string[]) {
  return left.length === right.length && left.every((item, index) => item === right[index]);
}
