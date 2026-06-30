import type { OrderWorkspaceState } from '../../hooks/useOrderWorkspace';
import { Button } from '../ui/Button';
import GlassCard from '../ui/GlassCard';
import OrderFilesPanel from './OrderFilesPanel';
import OrderMilestoneList from './OrderMilestoneList';
import OrderSummaryCard from './OrderSummaryCard';
import OrderSupportPanel from './OrderSupportPanel';

interface OrderDetailWorkspaceProps {
  workspace: OrderWorkspaceState;
  onOpenAccount: () => void;
}

export default function OrderDetailWorkspace({ workspace, onOpenAccount }: OrderDetailWorkspaceProps) {
  const { order } = workspace;

  if (!order) {
    return (
      <GlassCard className="p-12 text-center">
        <h2 className="text-2xl font-black text-white">输入订单编号查看进度</h2>
        <p className="mx-auto mt-3 max-w-md text-sm leading-6 text-white/50">
          如果还没有订单，请先提交需求或在用户中心查看已关联订单。
        </p>
        <Button className="mt-6" variant="secondary" onClick={onOpenAccount}>打开用户中心</Button>
      </GlassCard>
    );
  }

  return (
    <div className="space-y-6">
      <OrderSummaryCard order={order} />
      <OrderMilestoneList order={order} />
      <OrderFilesPanel files={workspace.files} />
      <OrderSupportPanel
        tickets={workspace.tickets}
        ticketCategory={workspace.ticketCategory}
        ticketTitle={workspace.ticketTitle}
        ticketContent={workspace.ticketContent}
        ticketMessage={workspace.ticketMessage}
        submittingTicket={workspace.submittingTicket}
        onTicketCategoryChange={workspace.setTicketCategory}
        onTicketTitleChange={workspace.setTicketTitle}
        onTicketContentChange={workspace.setTicketContent}
        onSubmitTicket={workspace.submitTicket}
      />
    </div>
  );
}
