import { useEffect, useState } from 'react';
import {
  createTicket,
  fetchOrder,
  fetchOrderFiles,
  fetchOrderTickets,
  getStudentToken,
  type AfterSalesTicket,
  type DeliverableFile,
  type ServiceOrder,
} from '../lib/services';
import { trackEvent } from '../lib/analytics';

export function useOrderWorkspace(initialOrderId = '') {
  const [orderNo, setOrderNo] = useState(initialOrderId);
  const [order, setOrder] = useState<ServiceOrder | null>(null);
  const [files, setFiles] = useState<DeliverableFile[]>([]);
  const [tickets, setTickets] = useState<AfterSalesTicket[]>([]);
  const [ticketTitle, setTicketTitle] = useState('');
  const [ticketContent, setTicketContent] = useState('');
  const [ticketCategory, setTicketCategory] = useState('运行问题');
  const [ticketMessage, setTicketMessage] = useState('');
  const [submittingTicket, setSubmittingTicket] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const hasToken = Boolean(getStudentToken());

  useEffect(() => {
    if (initialOrderId && getStudentToken()) {
      void loadOrder(initialOrderId);
    }
  }, [initialOrderId]);

  async function loadOrder(value: string) {
    const token = getStudentToken();
    if (!token) {
      setError('请先登录学生账户，再查询订单');
      return;
    }

    const clean = value.trim();
    if (!clean) {
      setError('请输入订单编号或需求编号');
      return;
    }

    setLoading(true);
    setError('');
    setOrder(null);
    setFiles([]);
    setTickets([]);
    setTicketMessage('');

    try {
      const data = await fetchOrder(clean, token);
      trackEvent({ eventType: 'ORDER_QUERY', target: 'order_lookup', detail: data.id });
      setOrder(data);
      await loadOrderAttachments(data.id);
    } catch (err) {
      setError(err instanceof Error ? err.message : '订单查询失败');
    } finally {
      setLoading(false);
    }
  }

  async function loadOrderAttachments(orderId: string) {
    try {
      setFiles(await fetchOrderFiles(orderId));
    } catch {
      setFiles([]);
    }

    try {
      setTickets(await fetchOrderTickets(orderId));
    } catch {
      setTickets([]);
    }
  }

  async function query(value = orderNo) {
    await loadOrder(value);
  }

  async function submitTicket() {
    if (!order) {
      return;
    }

    if (!ticketTitle.trim() || !ticketContent.trim()) {
      setTicketMessage('请填写问题标题和详细说明');
      return;
    }

    setSubmittingTicket(true);
    setTicketMessage('');

    try {
      const created = await createTicket(order.id, {
        category: ticketCategory,
        title: ticketTitle.trim(),
        content: ticketContent.trim(),
        priority: 'NORMAL',
      });
      setTickets((current) => [created, ...current]);
      setTicketTitle('');
      setTicketContent('');
      setTicketMessage('售后请求已提交，顾问会按订单上下文跟进');
      trackEvent({ eventType: 'FORM_SUBMIT', target: 'after_sales_ticket', detail: created.id });
    } catch (err) {
      setTicketMessage(err instanceof Error ? err.message : '售后请求提交失败');
    } finally {
      setSubmittingTicket(false);
    }
  }

  return {
    orderNo,
    setOrderNo,
    order,
    files,
    tickets,
    ticketTitle,
    setTicketTitle,
    ticketContent,
    setTicketContent,
    ticketCategory,
    setTicketCategory,
    ticketMessage,
    submittingTicket,
    loading,
    error,
    hasToken,
    query,
    submitTicket,
  };
}

export type OrderWorkspaceState = ReturnType<typeof useOrderWorkspace>;
