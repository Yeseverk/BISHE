import { useMemo, useState } from 'react';
import { createPayment, type Payment, type ServiceOrder } from '../lib/services';
import { trackEvent } from '../lib/analytics';

export type PaymentChannel = 'WECHAT' | 'ALIPAY' | 'BANK';
export type PaymentType = 'deposit' | 'final_payment' | 'consulting' | 'extra';
export type PaymentCheckKey = 'scope' | 'change' | 'manual';

export interface PaymentChecks {
  scope: boolean;
  change: boolean;
  manual: boolean;
}

export const channelOptions: Array<{ value: PaymentChannel; label: string; hint: string }> = [
  { value: 'WECHAT', label: '微信转账', hint: '推荐：添加顾问后按备注转账' },
  { value: 'ALIPAY', label: '支付宝转账', hint: '适合无法使用微信的客户' },
  { value: 'BANK', label: '银行卡转账', hint: '大额或企业付款可用' },
];

export const typeOptions: Array<{ value: PaymentType; label: string }> = [
  { value: 'deposit', label: '项目定金' },
  { value: 'final_payment', label: '尾款结算' },
  { value: 'extra', label: '增补需求' },
  { value: 'consulting', label: '咨询服务' },
];

export function usePaymentFlow(order?: ServiceOrder) {
  const [checks, setChecks] = useState<PaymentChecks>({ scope: false, change: false, manual: false });
  const [channel, setChannel] = useState<PaymentChannel>('WECHAT');
  const [paymentType, setPaymentType] = useState<PaymentType>('deposit');
  const [payment, setPayment] = useState<Payment | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const payAmount = Number(order?.unpaidAmount || 0);
  const allChecked = checks.scope && checks.change && checks.manual;
  const canCreate = Boolean(order && payAmount > 0 && allChecked && !submitting);

  const selectedChannel = useMemo(
    () => channelOptions.find((item) => item.value === channel) ?? channelOptions[0],
    [channel],
  );

  function setCheck(key: PaymentCheckKey, value: boolean) {
    setChecks((current) => ({ ...current, [key]: value }));
  }

  async function createPaymentRecord() {
    if (!order || !canCreate) {
      return;
    }

    setSubmitting(true);
    setError('');

    try {
      const result = await createPayment({
        orderId: order.id,
        paymentType,
        channel,
        amount: payAmount,
      });
      trackEvent({ eventType: 'PAYMENT_START', target: channel, detail: result.id });
      setPayment(result);
    } catch (err) {
      setError(err instanceof Error ? err.message : '支付单创建失败，请稍后重试');
    } finally {
      setSubmitting(false);
    }
  }

  return {
    order,
    checks,
    channel,
    setChannel,
    paymentType,
    setPaymentType,
    payment,
    submitting,
    error,
    payAmount,
    canCreate,
    selectedChannel,
    setCheck,
    createPaymentRecord,
  };
}

export type PaymentFlowState = ReturnType<typeof usePaymentFlow>;
