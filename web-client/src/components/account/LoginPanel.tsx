import GlassCard from '../ui/GlassCard';
import { Button } from '../ui/Button';

interface LoginPanelProps {
  contact: string;
  displayName: string;
  code: string;
  codeCooldown: number;
  loading: boolean;
  message: string;
  error: string;
  onContactChange: (value: string) => void;
  onDisplayNameChange: (value: string) => void;
  onCodeChange: (value: string) => void;
  onSendCode: () => void;
  onLogin: () => void;
}

export default function LoginPanel({
  contact,
  displayName,
  code,
  codeCooldown,
  loading,
  message,
  error,
  onContactChange,
  onDisplayNameChange,
  onCodeChange,
  onSendCode,
  onLogin,
}: LoginPanelProps) {
  return (
    <section className="mx-auto max-w-[560px]">
      <div className="mb-6 text-center">
        <span className="eyebrow">Account Portal</span>
        <h1 className="mt-5 text-3xl font-black leading-tight text-slate-950 sm:text-4xl">登录用户中心</h1>
        <p className="mx-auto mt-3 max-w-md text-sm leading-7 text-slate-600">
          使用提交需求时的手机号或邮箱登录，查看订单进度、付款记录和交付资料。
        </p>
      </div>

      <GlassCard className="p-6 sm:p-7">
        <span className="badge">Secure Login</span>
        <h2 className="mt-4 text-2xl font-black text-slate-950">验证码登录</h2>

        <form
          className="mt-6 space-y-4"
          onSubmit={(event) => {
            event.preventDefault();
            void onLogin();
          }}
        >
          <Field
            label="手机号或邮箱"
            value={contact}
            onChange={onContactChange}
            placeholder="13800138000 / name@example.com"
            autoComplete="username"
          />
          <Field
            label="称呼"
            value={displayName}
            onChange={onDisplayNameChange}
            placeholder="例如 谢同学"
            autoComplete="name"
          />
          <div>
            <div className="mb-2 flex items-center justify-between gap-3">
              <span className="block text-sm font-black text-slate-700">验证码</span>
              <span className="text-xs font-bold text-slate-400">6 位数字，5 分钟内有效</span>
            </div>
            <div className="grid grid-cols-[minmax(0,1fr)_96px] gap-2">
              <input
                className="field h-12 px-3 text-base font-bold tracking-[0.24em]"
                value={code}
                onChange={(event) => onCodeChange(event.target.value)}
                placeholder="000000"
                inputMode="numeric"
                autoComplete="one-time-code"
              />
              <Button
                type="button"
                variant="secondary"
                className="h-12 px-3"
                onClick={onSendCode}
                disabled={loading || codeCooldown > 0}
              >
                {codeCooldown > 0 ? `${codeCooldown}s` : '发送'}
              </Button>
            </div>
          </div>

          {message && <Notice tone="success" text={message} />}
          {error && <Notice tone="danger" text={error} />}

          <Button type="submit" block size="lg" disabled={loading}>
            {loading ? '处理中...' : '进入用户中心'}
          </Button>
        </form>

        <div className="mt-5 rounded-2xl border border-blue-100 bg-blue-50 p-4">
          <div className="text-sm font-black text-blue-800">本地提示</div>
          <p className="mt-2 text-xs leading-5 text-slate-600">
            开发环境验证码会进入后端日志；生产环境需要配置真实短信或邮件发送器。
          </p>
        </div>
      </GlassCard>
    </section>
  );
}

function Field({
  label,
  value,
  onChange,
  placeholder,
  autoComplete,
}: {
  label: string;
  value: string;
  onChange: (value: string) => void;
  placeholder: string;
  autoComplete?: string;
}) {
  return (
    <label className="block">
      <span className="mb-2 block text-sm font-black text-slate-700">{label}</span>
      <input
        className="field h-12 px-3"
        value={value}
        onChange={(event) => onChange(event.target.value)}
        placeholder={placeholder}
        autoComplete={autoComplete}
      />
    </label>
  );
}

function Notice({ tone, text }: { tone: 'success' | 'danger'; text: string }) {
  const toneClass =
    tone === 'success'
      ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
      : 'border-rose-200 bg-rose-50 text-rose-700';
  return <div className={`rounded-xl border p-3 text-sm font-bold ${toneClass}`}>{text}</div>;
}
