import { api } from '../api';
import { makeIdempotencyKey } from './idempotency';
import { getStudentToken } from './session';
import type { Payment } from './types';

export async function createPayment(input: {
  orderId: string;
  paymentType: 'deposit' | 'final_payment' | 'consulting' | 'extra';
  channel: 'WECHAT' | 'ALIPAY' | 'BANK';
  amount: number;
}) {
  const token = getStudentToken();
  if (!token) {
    throw new Error('请先登录后创建支付单');
  }
  return api.post<Payment>(
    '/public/payments',
    {
      orderId: input.orderId,
      paymentType: input.paymentType,
      channel: input.channel,
      clientRequestId: makeIdempotencyKey('pay'),
      amount: input.amount,
    },
    { studentToken: token },
  );
}
