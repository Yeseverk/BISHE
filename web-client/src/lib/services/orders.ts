import { api } from '../api';
import { getStudentToken } from './session';
import type { AfterSalesTicket, DeliverableFile, ServiceOrder } from './types';

export async function fetchOrder(number: string, token = getStudentToken()) {
  if (!token) {
    throw new Error('请先登录后查询订单');
  }
  return api.get<ServiceOrder>(`/public/orders/${encodeURIComponent(number)}`, {
    studentToken: token,
  });
}

export async function fetchOrderFiles(orderId: string) {
  const token = getStudentToken();
  if (!token) {
    throw new Error('请先登录后查看交付资料');
  }
  return api.get<DeliverableFile[]>(`/public/orders/${encodeURIComponent(orderId)}/files`, {
    studentToken: token,
  });
}

export async function fetchOrderTickets(orderId: string) {
  const token = getStudentToken();
  if (!token) {
    throw new Error('请先登录后查看售后工单');
  }
  return api.get<AfterSalesTicket[]>(`/public/orders/${encodeURIComponent(orderId)}/tickets`, {
    studentToken: token,
  });
}

export async function createTicket(orderId: string, input: {
  category: string;
  title: string;
  content: string;
  priority: 'LOW' | 'NORMAL' | 'HIGH' | 'URGENT';
}) {
  const token = getStudentToken();
  if (!token) {
    throw new Error('请先登录后提交售后工单');
  }
  return api.post<AfterSalesTicket>(
    `/public/orders/${encodeURIComponent(orderId)}/tickets`,
    input,
    { studentToken: token },
  );
}
