import type { AfterSalesTicket } from '../../lib/services';
import { Button } from '../ui/Button';
import GlassCard from '../ui/GlassCard';

interface OrderSupportPanelProps {
  tickets: AfterSalesTicket[];
  ticketCategory: string;
  ticketTitle: string;
  ticketContent: string;
  ticketMessage: string;
  submittingTicket: boolean;
  onTicketCategoryChange: (value: string) => void;
  onTicketTitleChange: (value: string) => void;
  onTicketContentChange: (value: string) => void;
  onSubmitTicket: () => void | Promise<void>;
}

export default function OrderSupportPanel({
  tickets,
  ticketCategory,
  ticketTitle,
  ticketContent,
  ticketMessage,
  submittingTicket,
  onTicketCategoryChange,
  onTicketTitleChange,
  onTicketContentChange,
  onSubmitTicket,
}: OrderSupportPanelProps) {
  return (
    <GlassCard className="p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h3 className="text-xl font-black text-white">售后支持</h3>
          <p className="mt-2 text-sm leading-6 text-white/50">
            运行环境、演示流程、学校补充要求或交付资料问题，都可以在这里提交给顾问。
          </p>
        </div>
        <span className="badge">{tickets.length} Tickets</span>
      </div>

      <div className="mt-5 grid gap-5 xl:grid-cols-[1fr_360px]">
        <TicketList tickets={tickets} />
        <TicketForm
          ticketCategory={ticketCategory}
          ticketTitle={ticketTitle}
          ticketContent={ticketContent}
          ticketMessage={ticketMessage}
          submittingTicket={submittingTicket}
          onTicketCategoryChange={onTicketCategoryChange}
          onTicketTitleChange={onTicketTitleChange}
          onTicketContentChange={onTicketContentChange}
          onSubmitTicket={onSubmitTicket}
        />
      </div>
    </GlassCard>
  );
}

function TicketList({ tickets }: { tickets: AfterSalesTicket[] }) {
  if (tickets.length === 0) {
    return (
      <div className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-5 text-sm text-white/42">
        暂无售后工单
      </div>
    );
  }

  return (
    <div className="space-y-3">
      {tickets.map((ticket) => (
        <div key={ticket.id} className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <div className="font-black text-white">{ticket.title}</div>
              <div className="mt-1 text-sm text-white/42">{ticket.category} · {ticket.priority}</div>
            </div>
            <span className="badge">{ticket.status}</span>
          </div>
          {ticket.resolution && (
            <p className="mt-3 rounded-xl bg-white/[0.04] p-3 text-sm leading-6 text-white/55">
              {ticket.resolution}
            </p>
          )}
        </div>
      ))}
    </div>
  );
}

function TicketForm({
  ticketCategory,
  ticketTitle,
  ticketContent,
  ticketMessage,
  submittingTicket,
  onTicketCategoryChange,
  onTicketTitleChange,
  onTicketContentChange,
  onSubmitTicket,
}: Omit<OrderSupportPanelProps, 'tickets'>) {
  return (
    <div className="rounded-[20px] border border-white/[0.08] bg-white/[0.035] p-4">
      <div className="text-sm font-black text-white">提交售后请求</div>
      <div className="mt-4 space-y-3">
        <select
          className="field h-11 px-3"
          value={ticketCategory}
          onChange={(event) => onTicketCategoryChange(event.target.value)}
        >
          <option value="运行问题">运行问题</option>
          <option value="演示答辩">演示答辩</option>
          <option value="资料补充">资料补充</option>
          <option value="需求变更">需求变更</option>
        </select>
        <input
          className="field h-11 px-3"
          value={ticketTitle}
          onChange={(event) => onTicketTitleChange(event.target.value)}
          placeholder="例如：本地启动报错"
        />
        <textarea
          className="field min-h-[110px] px-3 py-3"
          value={ticketContent}
          onChange={(event) => onTicketContentChange(event.target.value)}
          placeholder="描述你的环境、报错、学校新要求或需要补充的资料"
        />
      </div>
      {ticketMessage && (
        <div className="mt-3 rounded-xl border border-white/[0.08] bg-black/20 p-3 text-sm text-white/58">
          {ticketMessage}
        </div>
      )}
      <Button block className="mt-4" disabled={submittingTicket} onClick={() => void onSubmitTicket()}>
        {submittingTicket ? '提交中...' : '提交售后请求'}
      </Button>
    </div>
  );
}
